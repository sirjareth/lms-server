const Activity = require('../models/Activity');
const Enrollment = require('../models/Enrollment');
const Submission = require('../models/Submission');
const CheckResult = require('../models/CheckResult');

const deadlineClaims = new Map();
let sweepRunning = false;

async function saveMissedDeadlineResult(submission) {
  await CheckResult.findOneAndUpdate(
    { submission: submission._id },
    {
      testsTotal: 0,
      testsPassed: 0,
      tests: [],
      errorType: 'late',
      outputLog: 'Automatically marked failed because no submission was received before the due date.',
      durationMs: 0,
      checkedAt: submission.gradedAt || new Date()
    },
    { upsert: true }
  );
}

async function ensureDeadlineFailure(activityId, traineeId, dueAt, enrolledAt) {
  if (!dueAt || new Date(dueAt).getTime() > Date.now()) return null;
  if (enrolledAt && new Date(enrolledAt).getTime() > new Date(dueAt).getTime()) return null;

  const claimKey = `${activityId}:${traineeId}`;
  if (deadlineClaims.has(claimKey)) return deadlineClaims.get(claimKey);

  const claim = (async () => {
    let submission = await Submission.findOne({ activity: activityId, trainee: traineeId }).sort({ attemptNo: 1 });
    if (!submission) {
      submission = new Submission({
        activity: activityId,
        trainee: traineeId,
        githubUrl: '',
        attemptNo: 1,
        status: 'failed',
        gradeSource: 'auto',
        gradedAt: new Date(),
        deadlineMissed: true
      });

      try {
        await submission.save();
      } catch (error) {
        const existing = await Submission.findOne({ activity: activityId, trainee: traineeId }).sort({ attemptNo: 1 });
        if (!existing) throw error;
        submission = existing;
      }
    }

    if (submission.deadlineMissed) await saveMissedDeadlineResult(submission);
    return submission.deadlineMissed ? submission : null;
  })();

  deadlineClaims.set(claimKey, claim);
  try {
    return await claim;
  } finally {
    deadlineClaims.delete(claimKey);
  }
}

async function markExpiredActivitiesFailed() {
  if (sweepRunning) return 0;
  sweepRunning = true;
  let newlyFailed = 0;

  try {
    const now = new Date();
    const overdueActivities = await Activity.find({ dueAt: { $lte: now } })
      .populate({ path: 'session', select: 'batch' });

    for (const activity of overdueActivities) {
      const batchId = activity.session?.batch;
      if (!batchId) continue;

      const enrollments = await Enrollment.find({
        batch: batchId,
        status: 'active',
        enrolledAt: { $lte: activity.dueAt }
      }).select('user enrolledAt');

      for (const enrollment of enrollments) {
        const before = await Submission.exists({
          activity: activity._id,
          trainee: enrollment.user,
          deadlineMissed: true
        });
        await ensureDeadlineFailure(activity._id, enrollment.user, activity.dueAt, enrollment.enrolledAt);
        if (!before && await Submission.exists({ activity: activity._id, trainee: enrollment.user, deadlineMissed: true })) {
          newlyFailed += 1;
        }
      }
    }

    if (newlyFailed) {
      console.log(`[Deadline Monitor] Automatically failed ${newlyFailed} overdue activity submission(s).`);
    }
    return newlyFailed;
  } finally {
    sweepRunning = false;
  }
}

function startDeadlineMonitor(intervalMs = 60_000) {
  const runSweep = () => {
    markExpiredActivitiesFailed().catch((error) => {
      console.error('[Deadline Monitor] Sweep failed:', error);
    });
  };

  runSweep();
  return setInterval(runSweep, intervalMs);
}

module.exports = { ensureDeadlineFailure, markExpiredActivitiesFailed, startDeadlineMonitor };