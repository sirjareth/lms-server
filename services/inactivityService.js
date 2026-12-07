const Enrollment = require('../models/Enrollment');
const User = require('../models/User');

const INACTIVITY_WINDOW_MS = 3 * 24 * 60 * 60 * 1000;
let sweepRunning = false;

async function dropInactiveTrainees() {
  if (sweepRunning) return 0;
  sweepRunning = true;

  try {
    const now = new Date();
    const adminIds = await User.find({ isAdmin: true }).distinct('_id');
    const traineeEnrollments = { status: 'active', user: { $nin: adminIds } };

    // Give existing enrollments a three-day grace period because their historical
    // activity timestamps were not tracked before this feature was added.
    await Enrollment.updateMany(
      { ...traineeEnrollments, lastActivityAt: null },
      { $set: { lastActivityAt: now } }
    );

    const cutoff = new Date(now.getTime() - INACTIVITY_WINDOW_MS);
    const result = await Enrollment.updateMany(
      { ...traineeEnrollments, lastActivityAt: { $lt: cutoff } },
      { $set: { status: 'dropped', dropReason: 'inactivity', droppedAt: now } }
    );

    if (result.modifiedCount) {
      console.log('[Inactivity Monitor] Unenrolled ' + result.modifiedCount + ' inactive trainee enrollment(s).');
    }

    return result.modifiedCount || 0;
  } finally {
    sweepRunning = false;
  }
}

function startInactivityMonitor(intervalMs = 15 * 60 * 1000) {
  const run = () => dropInactiveTrainees().catch((error) => {
    console.error('[Inactivity Monitor] Sweep failed:', error);
  });

  run();
  return setInterval(run, intervalMs);
}

module.exports = { dropInactiveTrainees, startInactivityMonitor };
