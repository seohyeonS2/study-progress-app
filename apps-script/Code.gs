/** @OnlyCurrentDoc */

const COLUMNS = {
  tasks: ['id', 'date', 'subject', 'book_id', 'from', 'to', 'unit', 'done', 'done_at'],
  books: ['id', 'title', 'subject', 'total', 'unit', 'status'],
  quotes: ['text'],
};
// Filled in by a script or a checkbox column, so they do not make a row "non-blank".
const AUTO_COLUMNS = ['id', 'done', 'done_at'];
const LOCK_WAIT_MS = 10000;
let timeZone;

function doGet() {
  try {
    let tasks = readTable('tasks');
    let books = readTable('books');
    if (rowsNeedingId(tasks, true).length || rowsNeedingId(books, false).length) {
      const locked = withLock(() => {
        // Another request may have assigned ids while this one waited.
        tasks = readTable('tasks');
        books = readTable('books');
        assignIds(tasks, 't', true);
        assignIds(books, 'b', false);
      });
      if (!locked) return json({ error: 'busy' });
    }
    return json({
      tasks: tasks.rows.map(toTask),
      books: books.rows.map(toBook),
      quotes: readTable('quotes').rows.map(({ cells }) => text(cells.text)),
    });
  } catch (err) {
    return json({ error: err.message });
  }
}

function doPost(e) {
  let body;
  try {
    body = JSON.parse(e.postData.contents);
  } catch (err) {
    return json({ ok: false, error: 'bad_request' });
  }
  if (!body || body.action !== 'toggle' || typeof body.done !== 'boolean' ||
      !['string', 'number'].includes(typeof body.id) || !text(body.id)) {
    return json({ ok: false, error: 'bad_request' });
  }
  try {
    let found = false;
    const locked = withLock(() => {
      found = setDone(text(body.id), body.done, checkTime(body.checked_at));
    });
    if (!locked) return json({ ok: false, error: 'busy' });
    return json(found ? { ok: true } : { ok: false, error: 'not_found' });
  } catch (err) {
    return json({ ok: false, error: err.message });
  }
}

// Checks made offline arrive later, so the app sends when they were made.
function checkTime(millis) {
  return Number.isFinite(millis) ? new Date(millis) : new Date();
}

function setDone(id, done, time) {
  const tasks = readTable('tasks');
  const task = tasks.rows.find(({ cells }) => text(cells.id) === id);
  if (!task) return false;
  // The app retries requests, so a repeat must keep the original done_at.
  if (isTrue(task.cells.done) === done) return true;
  tasks.sheet.getRange(task.row, tasks.columns.done).setValue(done);
  const doneAt = tasks.sheet.getRange(task.row, tasks.columns.done_at);
  if (done) doneAt.setValue(time).setNumberFormat('yyyy-mm-dd hh:mm:ss');
  else doneAt.clearContent();
  return true;
}

function withLock(work) {
  const lock = LockService.getScriptLock();
  if (!lock.tryLock(LOCK_WAIT_MS)) return false;
  try {
    work();
    SpreadsheetApp.flush();
    return true;
  } finally {
    lock.releaseLock();
  }
}

function readTable(name) {
  const sheet = SpreadsheetApp.getActiveSpreadsheet().getSheetByName(name);
  if (!sheet) throw new Error(`'${name}' 탭이 없습니다`);
  const [header, ...body] = sheet.getDataRange().getValues();
  const names = header.map((value) => text(value).toLowerCase());
  const columns = {};
  COLUMNS[name].forEach((column) => {
    const index = names.indexOf(column);
    if (index < 0) throw new Error(`'${name}' 탭에 '${column}' 열이 없습니다`);
    columns[column] = index + 1;
  });
  const contentColumns = COLUMNS[name].filter((column) => !AUTO_COLUMNS.includes(column));
  const rows = body
    .map((values, i) => {
      const cells = {};
      COLUMNS[name].forEach((column) => { cells[column] = values[columns[column] - 1]; });
      return { row: i + 2, cells };
    })
    .filter(({ cells }) => contentColumns.some((column) => text(cells[column]) !== ''));
  return { sheet, columns, rows };
}

function rowsNeedingId(table, replaceDuplicates) {
  const seen = new Set();
  return table.rows.filter(({ cells }) => {
    const id = text(cells.id);
    if (!id || (replaceDuplicates && seen.has(id))) return true;
    seen.add(id);
    return false;
  });
}

function assignIds(table, prefix, replaceDuplicates) {
  const used = new Set(table.rows.map(({ cells }) => text(cells.id)));
  rowsNeedingId(table, replaceDuplicates).forEach((item) => {
    let id;
    do {
      // The letter prefix keeps Sheets from reading ids like 12345678 or 1234e567 as numbers.
      id = prefix + Utilities.getUuid().replace(/-/g, '').slice(0, 8);
    } while (used.has(id));
    used.add(id);
    table.sheet.getRange(item.row, table.columns.id).setValue(id);
    item.cells.id = id;
  });
}

function toTask({ row, cells }) {
  return {
    row,
    id: text(cells.id),
    date: text(cells.date),
    subject: text(cells.subject),
    book_id: text(cells.book_id),
    from: numberOrText(cells.from),
    to: numberOrText(cells.to),
    unit: text(cells.unit),
    done: isTrue(cells.done),
    done_at: text(cells.done_at, 'yyyy-MM-dd HH:mm:ss'),
  };
}

function toBook({ row, cells }) {
  return {
    row,
    id: text(cells.id),
    title: text(cells.title),
    subject: text(cells.subject),
    total: numberOrText(cells.total),
    unit: text(cells.unit),
    status: text(cells.status),
  };
}

function text(value, dateFormat = 'yyyy-MM-dd') {
  if (value instanceof Date) {
    if (!timeZone) timeZone = SpreadsheetApp.getActiveSpreadsheet().getSpreadsheetTimeZone();
    return Utilities.formatDate(value, timeZone, dateFormat);
  }
  return value === null || value === undefined ? '' : String(value).trim();
}

// Unreadable values stay as text so the app can report the row as a typo.
function numberOrText(value) {
  const raw = text(value);
  if (raw === '') return null;
  const number = Number(raw);
  return Number.isFinite(number) ? number : raw;
}

function isTrue(value) {
  return value === true || text(value).toUpperCase() === 'TRUE';
}

function json(data) {
  return ContentService.createTextOutput(JSON.stringify(data))
    .setMimeType(ContentService.MimeType.JSON);
}
