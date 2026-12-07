const Submission = require('../models/Submission');
const CheckResult = require('../models/CheckResult');
const Activity = require('../models/Activity');
const Session = require('../models/Session');
const Enrollment = require('../models/Enrollment');
const { errorHandler } = require('../auth');
const { processSubmission } = require('../services/checkerService');
const { acquireCheckerLock, releaseCheckerLock, getCheckerStatus } = require('../services/checkerLockService');
const { ensureDeadlineFailure, ensureOverdueFailuresForTrainee } = require('../services/deadlineService');

async function canManageActivity(user, activityId) {
  if (user?.isAdmin) return true;

  const activity = await Activity.findById(activityId).populate({
    path: 'session',
    populate: { path: 'batch', select: 'trainers' }
  });
  const trainers = activity?.session?.batch?.trainers || [];
  return trainers.some((trainer) => trainer?._id?.toString() === user?.id);
}

function launchLockedCheck(submissionId) {
  processSubmission(submissionId)
    .catch(async (err) => {
      console.error('[Auto-Checker Execution Error]:', err);
      const checkedAt = new Date();
      await Submission.findByIdAndUpdate(submissionId, { status: 'failed', gradeSource: 'auto', gradedBy: null, gradedAt: checkedAt });
      await CheckResult.findOneAndUpdate(
        { submission: submissionId },
        { testsTotal: 0, testsPassed: 0, tests: [], errorType: 'error', outputLog: `Checker stopped unexpectedly: ${err.message}`, durationMs: 0, checkedAt },
        { upsert: true }
      );
    })
    .finally(() => releaseCheckerLock(submissionId).catch((err) => console.error('[Auto-Checker] Could not release global lock:', err)));
}

module.exports.getCheckerStatus = async (req, res) => {
  try {
    return res.status(200).send(await getCheckerStatus());
  } catch (error) {
    return errorHandler(error, req, res);
  }
};
module.exports.createSubmission = async (req, res) => {
  try {
    const { activityId, githubUrl } = req.body;
    const traineeId = req.user.id;

    const activity = await Activity.findById(activityId).populate({
      path: 'session',
      select: 'batch status'
    });
    if (!activity) return res.status(404).send({ message: "Activity not found" });
    if (activity.session.status !== 'published') return res.status(404).send({ message: 'Activity not found' });

    // Check enrollment
    const enrollment = await Enrollment.findOne({
      user: traineeId,
      batch: activity.session.batch,
      status: 'active'
    });
    if (!enrollment) return res.status(403).send({ message: "Not actively enrolled in this batch" });
    // If no attempt existed by the deadline, record the automatic failure first.
    await ensureDeadlineFailure(activity._id, traineeId, activity.dueAt, enrollment.enrolledAt);

    // Check if latest attempt is still processing
    const lastAttempt = await Submission.findOne({
      activity: activityId,
      trainee: traineeId
    }).sort({ attemptNo: -1 });

    if (lastAttempt && (lastAttempt.status === 'queued' || lastAttempt.status === 'checking')) {
      return res.status(409).send({ message: "Latest attempt is still processing" });
    }
    const nextAttemptNo = lastAttempt ? lastAttempt.attemptNo + 1 : 1;

    const isManualReview = activity.checkingMethod === 'manual';
    const submission = new Submission({
      activity: activityId,
      trainee: traineeId,
      githubUrl,
      attemptNo: nextAttemptNo,
      status: isManualReview ? 'pending_review' : 'queued'
    });

    if (isManualReview) {
      await submission.save();
      return res.status(201).send({ message: 'Submission received and waiting for trainer review', submission });
    }

    const lockAcquired = await acquireCheckerLock(submission._id);
    if (!lockAcquired) {
      return res.status(409).send({ message: 'Another trainee activity is currently being checked. Please wait and try again.' });
    }

    try {
      await submission.save();
    } catch (saveError) {
      await releaseCheckerLock(submission._id);
      throw saveError;
    }

    // Run the single globally locked auto-checker asynchronously.
    launchLockedCheck(submission._id);
    return res.status(201).send({ message: "Submission created and queued for checking", submission });
  } catch (error) {
    return errorHandler(error, req, res);
  }
};

module.exports.getMySubmissions = async (req, res) => {
  try {
    await ensureOverdueFailuresForTrainee(req.user.id);
    const submissions = await Submission.find({
      trainee: req.user.id
    })
      .populate('gradedBy', 'firstName lastName email')
      .sort({ attemptNo: -1 });
    return res.status(200).send(submissions);
  } catch (error) {
    return errorHandler(error, req, res);
  }
};

module.exports.getSubmissionResult = async (req, res) => {
  try {
    const submission = await Submission.findById(req.params.id)
      .populate('activity', '-testSuite')
      .populate('trainee', 'firstName lastName email')
      .populate('gradedBy', 'firstName lastName email');

    if (!submission) return res.status(404).send({ message: "Submission not found" });

    if (!req.user.isAdmin && submission.trainee._id.toString() !== req.user.id) {
      return res.status(403).send({ message: "Access forbidden" });
    }

    const checkResult = await CheckResult.findOne({ submission: submission._id });
    return res.status(200).send({ submission, checkResult });
  } catch (error) {
    return errorHandler(error, req, res);
  }
};

module.exports.gradeSubmission = async (req, res) => {
  try {
    const { status } = req.body;

    if (status !== 'passed' && status !== 'failed') {
      return res.status(400).send({ message: 'status must be "passed" or "failed"' });
    }

    const submission = await Submission.findById(req.params.id);
    if (!submission) return res.status(404).send({ message: 'Submission not found' });

    if (!await canManageActivity(req.user, submission.activity)) {
      return res.status(403).send({ message: 'You can only manually grade submissions for batches assigned to you.' });
    }

    if (submission.status === 'queued' || submission.status === 'checking') {
      return res.status(409).send({ message: 'Wait for the automatic check to finish before manually grading this submission.' });
    }

    submission.status = status;
    submission.gradeSource = 'manual';
    submission.gradedBy = req.user.id;
    submission.gradedAt = new Date();
    await submission.save();
    await submission.populate('gradedBy', 'firstName lastName email');

    return res.status(200).send({ message: 'Submission graded', submission });
  } catch (error) {
    return errorHandler(error, req, res);
  }
};

module.exports.recheckSubmission = async (req, res) => {
  try {
    const submission = await Submission.findById(req.params.id);

    if (!submission) return res.status(404).send({ message: "Submission not found" });

    if (!req.user.isAdmin && submission.trainee.toString() !== req.user.id) {
      return res.status(403).send({ message: "Access forbidden" });
    }

    const activity = await Activity.findById(submission.activity);
    if (activity?.checkingMethod === 'manual') {
      return res.status(409).send({ message: 'This activity is manually checked. Submit the repository again to create a new review attempt.' });
    }

    const lockAcquired = await acquireCheckerLock(submission._id);
    if (!lockAcquired) {
      return res.status(409).send({ message: 'Another trainee activity is currently being checked. Please wait and try again.' });
    }

    submission.status = 'queued';
    submission.gradeSource = 'auto';
    try {
      await submission.save();
    } catch (saveError) {
      await releaseCheckerLock(submission._id);
      throw saveError;
    }

    // Re-run under the same global checker lock.
    launchLockedCheck(submission._id);
    return res.status(200).send({ message: "Re-queued for checking", submission });
  } catch (error) {
    return errorHandler(error, req, res);
  }
};

module.exports.getActivitySubmissions = async (req, res) => {
  try {
    const allowed = await canManageActivity(req.user, req.params.activityId);
    if (!allowed) {
      return res.status(403).send({ message: 'You can only view submissions for batches assigned to you.' });
    }

    const submissions = await Submission.find({ activity: req.params.activityId })
      .populate('trainee', 'firstName lastName email')
      .populate('gradedBy', 'firstName lastName email')
      .sort({ submittedAt: -1 });
    return res.status(200).send(submissions);
  } catch (error) {
    return errorHandler(error, req, res);
  }
};
