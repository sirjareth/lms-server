const Session = require('../models/Session');

async function publishScheduledSessions() {
  const result = await Session.updateMany(
    { status: 'scheduled', publishAt: { $lte: new Date() } },
    { $set: { status: 'published' }, $unset: { publishAt: 1 } }
  );
  if (result.modifiedCount) {
    console.log(`[Publication Scheduler] Published ${result.modifiedCount} scheduled session(s).`);
  }
  return result.modifiedCount;
}

function startPublicationMonitor(intervalMs = 15_000) {
  const run = () => publishScheduledSessions().catch((error) => {
    console.error('[Publication Scheduler] Failed to publish scheduled sessions:', error);
  });
  run();
  return setInterval(run, intervalMs);
}

module.exports = { publishScheduledSessions, startPublicationMonitor };