const mongoose = require('mongoose');

const checkerLockSchema = new mongoose.Schema({
  _id: { type: String, required: true },
  busy: { type: Boolean, default: false },
  submission: { type: mongoose.Schema.Types.ObjectId, ref: 'Submission', default: null },
  startedAt: { type: Date, default: null }
}, { versionKey: false });

module.exports = mongoose.model('CheckerLock', checkerLockSchema);