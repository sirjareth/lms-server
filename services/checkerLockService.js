const CheckerLock = require('../models/CheckerLock');
const Submission = require('../models/Submission');
const CheckResult = require('../models/CheckResult');

const LOCK_ID = 'global-auto-checker';

async function acquireCheckerLock(submissionId) {
  const lock = await CheckerLock.findOneAndUpdate(
    { _id: LOCK_ID, busy: false },
    { $set: { busy: true, submission: submissionId, startedAt: new Date() } },
    { new: true }
  );
  if (lock) return true;

  try {
    await CheckerLock.create({ _id: LOCK_ID, busy: true, submission: submissionId, startedAt: new Date() });
    return true;
  } catch (error) {
    if (error.code === 11000) return false;
    throw error;
  }
}

async function releaseCheckerLock(submissionId) {
  await CheckerLock.updateOne(
    { _id: LOCK_ID, submission: submissionId, busy: true },
    { $set: { busy: false, submission: null, startedAt: null } }
  );
}

async function getCheckerStatus() {
  const lock = await CheckerLock.findById(LOCK_ID).select('busy');
  return { busy: Boolean(lock?.busy) };
}

async function recoverInterruptedChecks() {
  const interrupted = await Submission.find({ status: { $in: ['queued', 'checking'] } }).select('_id');
  const checkedAt = new Date();

  for (const submission of interrupted) {
    await Submission.updateOne(
      { _id: submission._id, status: { $in: ['queued', 'checking'] } },
      { $set: { status: 'failed', gradeSource: 'auto', gradedBy: null, gradedAt: checkedAt } }
    );
    await CheckResult.findOneAndUpdate(
      { submission: submission._id },
      {
        $set: {
          testsTotal: 0,
          testsPassed: 0,
          tests: [],
          errorType: 'error',
          outputLog: 'The server restarted before this activity check could finish. Please resubmit the activity.',
          durationMs: 0,
          checkedAt
        }
      },
      { upsert: true }
    );
  }

  await CheckerLock.updateOne(
    { _id: LOCK_ID },
    { $set: { busy: false, submission: null, startedAt: null } },
    { upsert: true }
  );

  if (interrupted.length) {
    console.warn(`[Auto-Checker] Marked ${interrupted.length} interrupted submission(s) as failed after server startup.`);
  }
}

module.exports = { acquireCheckerLock, releaseCheckerLock, getCheckerStatus, recoverInterruptedChecks };