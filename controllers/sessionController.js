const Session = require('../models/Session');
const Activity = require('../models/Activity');
const Enrollment = require('../models/Enrollment');
const { errorHandler } = require('../auth');
const { publishScheduledSessions } = require('../services/publicationService');

function getPublicationSettings(status, publishAt) {
  const resolvedStatus = status || 'published';
  if (!['draft', 'scheduled', 'published'].includes(resolvedStatus)) {
    return { error: 'status must be draft, scheduled, or published' };
  }
  if (resolvedStatus !== 'scheduled') return { status: resolvedStatus, publishAt: undefined };
  const scheduledAt = publishAt ? new Date(publishAt) : null;
  if (!scheduledAt || Number.isNaN(scheduledAt.getTime()) || scheduledAt <= new Date()) {
    return { error: 'Scheduled publication must be set to a future date and time.' };
  }
  return { status: resolvedStatus, publishAt: scheduledAt };
}

module.exports.createSession = async (req, res) => {
  try {
    const { batch, code, title, order, discussedAt, status, publishAt } = req.body;
    const publication = getPublicationSettings(status, publishAt);
    if (publication.error) return res.status(400).send({ message: publication.error });
    const session = await Session.create({ batch, code, title, order, discussedAt, ...publication });
    return res.status(201).send({ message: "Session created successfully", session });
  } catch (error) {
    return errorHandler(error, req, res);
  }
};


module.exports.getBatchSessions = async (req, res) => {
  try {
    const { batchId } = req.params;

    await publishScheduledSessions();

    // Determine user role or check active enrollment
    const isTrainerOrAdmin = req.user.isAdmin || req.user.role === 'trainer' || req.user.role === 'admin';

    if (!isTrainerOrAdmin) {
      const activeEnrollment = await Enrollment.findOne({
        user: req.user.id,
        batch: batchId,
        status: 'active'
      });
      if (!activeEnrollment) {
        return res.status(403).send({ message: "Access forbidden: Not actively enrolled in this batch" });
      }
    }

    // Get sessions sorted by order (ascending)
    const sessionFilter = isTrainerOrAdmin
      ? { batch: batchId }
      : { batch: batchId, $or: [{ status: 'published' }, { status: { $exists: false } }] };
    const sessions = await Session.find(sessionFilter).sort({ order: 1 });

    // Populate activity for each session
    const sessionsWithActivities = await Promise.all(
      sessions.map(async (sess) => {
        const activity = await Activity.findOne({ session: sess._id }).lean();
        const sessObj = sess.toObject();
        sessObj.activity = activity || null;
        return sessObj;
      })
    );

    return res.status(200).send(sessionsWithActivities);
  } catch (error) {
    return errorHandler(error, req, res);
  }
};

module.exports.getSession = async (req, res) => {
  try {
    await publishScheduledSessions();
    const session = await Session.findById(req.params.id).populate('batch');
    if (!session) return res.status(404).send({ message: "Session not found" });

    const isTrainerOrAdmin = req.user.isAdmin || req.user.role === 'trainer' || req.user.role === 'admin';

    if (!isTrainerOrAdmin) {
      if (session.status !== 'published') return res.status(404).send({ message: 'Session not found' });
      const activeEnrollment = await Enrollment.findOne({
        user: req.user.id,
        batch: session.batch._id,
        status: 'active'
      });
      if (!activeEnrollment) {
        return res.status(403).send({ message: 'Access forbidden: Not actively enrolled in this batch' });
      }
    }

    const sessObj = session.toObject();
    const activity = await Activity.findOne({ session: session._id }).lean();
    sessObj.activity = activity || null;

    return res.status(200).send(sessObj);
  } catch (error) {
    return errorHandler(error, req, res);
  }
};

module.exports.updateSession = async (req, res) => {
  try {
    const session = await Session.findById(req.params.id);
    if (!session) return res.status(404).send({ message: 'Session not found' });
    const { code, title, order, discussedAt, status, publishAt } = req.body;
    const publication = getPublicationSettings(status || session.status, publishAt);
    if (publication.error) return res.status(400).send({ message: publication.error });
    if (publication.status === 'scheduled') {
      const activity = await Activity.findOne({ session: session._id });
      if (activity?.dueAt && publication.publishAt >= activity.dueAt) {
        return res.status(400).send({ message: 'Scheduled publication must be earlier than the activity due date.' });
      }
    }
    session.code = code ?? session.code;
    session.title = title ?? session.title;
    session.order = order ?? session.order;
    if (discussedAt !== undefined) session.discussedAt = discussedAt;
    session.status = publication.status;
    session.publishAt = publication.publishAt;
    await session.save();
    return res.status(200).send({ message: "Session updated successfully", session });
  } catch (error) {
    return errorHandler(error, req, res);
  }
};

module.exports.deleteSession = async (req, res) => {
  try {
    const sessionId = req.params.id;

    // 1. Delete associated Activity if exists
    await Activity.deleteMany({ session: sessionId });

    // 2. Delete Session
    const session = await Session.findByIdAndDelete(sessionId);
    if (!session) return res.status(404).send({ message: "Session not found" });

    return res.status(200).send({ message: "Session and linked activity deleted successfully" });
  } catch (error) {
    return errorHandler(error, req, res);
  }
};

module.exports.reorderSessions = async (req, res) => {
  try {
    const { sessionIds } = req.body;

    if (!Array.isArray(sessionIds)) {
      return res.status(400).send({ message: "sessionIds must be an array" });
    }

    const updates = sessionIds.map((id, index) => ({
      updateOne: {
        filter: { _id: id },
        update: { order: index + 1 }
      }
    }));

    await Session.bulkWrite(updates);
    return res.status(200).send({ message: "Sessions reordered successfully" });
  } catch (error) {
    return errorHandler(error, req, res);
  }
};
