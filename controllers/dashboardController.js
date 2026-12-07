const Session = require('../models/Session');
const Activity = require('../models/Activity');
const Submission = require('../models/Submission');
const CheckResult = require('../models/CheckResult');
const Enrollment = require('../models/Enrollment');
const { errorHandler } = require('../auth');

module.exports.getTraineeDashboard = async (req, res) => {
  try {
    const { batchId } = req.params;
    const traineeId = req.user.id;

    if (!req.user.isAdmin) {
      const enrollment = await Enrollment.findOne({
        user: traineeId,
        batch: batchId,
        status: 'active'
      });
      if (!enrollment) {
        return res.status(403).send({ message: "Access forbidden: Not actively enrolled in this batch" });
      }
    }

    const sessions = await Session.find({ batch: batchId, $or: [{ status: 'published' }, { status: { $exists: false } }] }).sort({ order: 1 });

    let passedCount = 0;
    let totalActivities = 0;

    const dashboardSessions = await Promise.all(sessions.map(async (session) => {
      const activity = await Activity.findOne({ session: session._id });

      let submissionData = { status: 'notSubmitted' };

      if (activity) {
        totalActivities++;
        const latestSubmission = await Submission.findOne({
          activity: activity._id,
          trainee: traineeId
        })
        .sort({ attemptNo: -1 })
        .populate('gradedBy', 'firstName lastName');

        if (latestSubmission) {
          let testsPassed = null;
          let testsTotal = null;

          if (latestSubmission.status === 'passed' || latestSubmission.status === 'failed') {
            const checkResult = await CheckResult.findOne({ submission: latestSubmission._id });
            if (checkResult) {
              testsPassed = checkResult.testsPassed;
              testsTotal = checkResult.testsTotal;
            }
          }

          if (latestSubmission.status === 'passed') {
            passedCount++;
          }

          submissionData = {
            id: latestSubmission._id,
            status: latestSubmission.status,
            githubUrl: latestSubmission.githubUrl,
            gradeSource: latestSubmission.gradeSource,
            gradedByName: latestSubmission.gradedBy
              ? `${latestSubmission.gradedBy.firstName} ${latestSubmission.gradedBy.lastName}`
              : (latestSubmission.gradeSource === 'auto' ? 'Kodigo auto-checker' : null),
            gradedAt: latestSubmission.gradedAt,
            submittedAt: latestSubmission.submittedAt,
            testsPassed,
            testsTotal
          };
        }
      }

      return {
        session,
        activity: activity ? { id: activity._id, title: activity.title, type: activity.type, dueAt: activity.dueAt } : null,
        submission: submissionData
      };
    }));

    return res.status(200).send({
      batchId,
      totals: {
        passed: passedCount,
        total: totalActivities
      },
      sessions: dashboardSessions
    });
  } catch (error) {
    return errorHandler(error, req, res);
  }
};

module.exports.getTrainerDashboard = async (req, res) => {
  try {
    const { batchId } = req.params;

    // 1. Total Students enrolled in batch
    const totalStudents = await Enrollment.countDocuments({ batch: batchId, status: 'active' });

    const sessions = await Session.find({ batch: batchId }).sort({ order: 1 });
    const publishedSessionIds = sessions.filter((session) => session.status === 'published').map((session) => session._id);
    const activityIds = (await Activity.find({ session: { $in: publishedSessionIds } })).map(a => a._id);

    // 2. Checking Now (Submissions in queued or checking status)
    const checkingNow = await Submission.countDocuments({
        activity: { $in: activityIds },
        status: { $in: ['queued', 'checking'] }
    });

    // Count only the latest attempt for each trainee/activity pair. Earlier
    // failures no longer count after a later attempt has passed.
    const failedAttemptGroups = await Submission.aggregate([
      { $match: { activity: { $in: activityIds } } },
      { $sort: { activity: 1, trainee: 1, attemptNo: -1, submittedAt: -1, _id: -1 } },
      {
        $group: {
          _id: { activity: '$activity', trainee: '$trainee' },
          latestStatus: { $first: '$status' }
        }
      },
      { $match: { latestStatus: 'failed' } },
      { $count: 'total' }
    ]);
    const failedAttemptsTotal = failedAttemptGroups[0]?.total || 0;

    const sessionStats = await Promise.all(sessions.map(async (session) => {
      const activity = await Activity.findOne({ session: session._id });
      const emptyStats = {
        eligible: 0,
        submitted: 0,
        notSubmitted: 0,
        passed: 0,
        failed: 0,
        checking: 0,
        manualReview: 0,
        checkerError: 0,
        passRate: '0%',
        passRateNum: 0
      };

      if (!activity) return { session, activity: null, stats: emptyStats };

      // Trainees who enroll after an activity's deadline are not counted as
      // expected submitters for that activity.
      const dueAt = activity.dueAt ? new Date(activity.dueAt) : null;
      const eligibleThrough = dueAt && dueAt < new Date() ? dueAt : new Date();
      const eligibleEnrollments = await Enrollment.find({
        batch: session.batch,
        status: { $in: ['active', 'dropped', 'completed'] },
        $or: [
          { enrolledAt: { $lte: eligibleThrough } },
          { enrolledAt: { $exists: false } }
        ]
      }).select('user').lean();
      const eligibleTraineeIds = eligibleEnrollments.map((enrollment) => enrollment.user);

      const submissions = eligibleTraineeIds.length > 0 ? await Submission.aggregate([
        { $match: { activity: activity._id, trainee: { $in: eligibleTraineeIds } } },
        { $sort: { trainee: 1, attemptNo: -1, submittedAt: -1, _id: -1 } },
        {
          $group: {
            _id: '$trainee',
            latestStatus: { $first: '$status' },
            deadlineMissed: { $first: '$deadlineMissed' }
          }
        }
      ]) : [];

      const submittedAttempts = submissions.filter((submission) => !submission.deadlineMissed);
      const passed = submittedAttempts.filter((submission) => submission.latestStatus === 'passed').length;
      const failed = submittedAttempts.filter((submission) => submission.latestStatus === 'failed').length;
      const checking = submittedAttempts.filter((submission) => ['queued', 'checking'].includes(submission.latestStatus)).length;
      const manualReview = submittedAttempts.filter((submission) => submission.latestStatus === 'pending_review').length;
      const checkerError = submittedAttempts.filter((submission) => submission.latestStatus === 'error').length;
      const submitted = submittedAttempts.length;
      const graded = passed + failed;
      const passRateNum = graded > 0 ? Math.round((passed / graded) * 100) : 0;

      return {
        session,
        activity: { id: activity._id, title: activity.title, type: activity.type, checkingMethod: activity.checkingMethod || 'auto' },
        stats: {
          eligible: eligibleEnrollments.length,
          submitted,
          notSubmitted: Math.max(0, eligibleEnrollments.length - submitted),
          passed,
          failed,
          checking,
          manualReview,
          checkerError,
          passRate: `${passRateNum}%`,
          passRateNum
        }
      };
    }));

    // 4. Avg Pass Rate for Batch
    const activitiesWithSubmissions = sessionStats.filter((item) => (
      item.activity
      && (item.session.status === 'published' || !item.session.status)
      && item.stats.passed + item.stats.failed > 0
    ));
    const avgPassRateBatch = activitiesWithSubmissions.length > 0
      ? Math.round(activitiesWithSubmissions.reduce((sum, item) => sum + item.stats.passRateNum, 0) / activitiesWithSubmissions.length)
      : 0;

    return res.status(200).send({
      batchId,
      summary: {
        totalStudents,
        checkingNow,
        failedAttemptsTotal,
        avgPassRateBatch
      },
      sessionStats
    });
  } catch (error) {
    return errorHandler(error, req, res);
  }
};
