const API = "/api/students";

const rowsEl = document.getElementById("rows");
const emptyEl = document.getElementById("empty");
const searchEl = document.getElementById("search");
const formDialog = document.getElementById("formDialog");
const deleteDialog = document.getElementById("deleteDialog");
const form = document.getElementById("form");
const formError = document.getElementById("formError");
const saveBtn = document.getElementById("saveBtn");
const toastEl = document.getElementById("toast");

let students = [];
let pendingDeleteId = null;
let searchTimer = null;
let toastTimer = null;

// ---------- API calls ----------

async function request(url, options) {
  const res = await fetch(url, options);
  const data = await res.json();
  if (!res.ok) throw new Error(data.error || "Something went wrong");
  return data;
}

async function loadStudents() {
  const q = encodeURIComponent(searchEl.value.trim());
  try {
    students = await request(`${API}?q=${q}`);
    render();
  } catch (err) {
    showToast("Could not load students. Is the server running?", true);
  }
}

// ---------- Rendering ----------

function render() {
  rowsEl.innerHTML = "";

  students.forEach((s) => {
    const tr = document.createElement("tr");

    const nameTd = document.createElement("td");
    const name = document.createElement("div");
    name.className = "student-name";
    name.textContent = s.name;
    const email = document.createElement("div");
    email.className = "student-email";
    email.textContent = s.email;
    nameTd.append(name, email);

    const courseTd = document.createElement("td");
    courseTd.textContent = s.course;

    const yearTd = document.createElement("td");
    const chip = document.createElement("span");
    chip.className = "year-chip";
    chip.textContent = `Year ${s.year}`;
    yearTd.append(chip);

    const phoneTd = document.createElement("td");
    phoneTd.textContent = s.phone || "Not added";

    const actionTd = document.createElement("td");
    actionTd.className = "right";
    const editBtn = makeLink("Edit", () => openForm(s));
    const delBtn = makeLink("Delete", () => openDelete(s));
    delBtn.classList.add("danger");
    actionTd.append(editBtn, delBtn);

    tr.append(nameTd, courseTd, yearTd, phoneTd, actionTd);
    rowsEl.append(tr);
  });

  if (students.length === 0) {
    emptyEl.hidden = false;
    emptyEl.textContent = searchEl.value.trim()
      ? "No students match your search. Try a different name, email or course."
      : "No students yet. Select Add student to create the first record.";
  } else {
    emptyEl.hidden = true;
  }

  updateStats();
}

function makeLink(label, onClick) {
  const b = document.createElement("button");
  b.type = "button";
  b.className = "link";
  b.textContent = label;
  b.addEventListener("click", onClick);
  return b;
}

async function updateStats() {
  // Stats always cover all students, not just the search results.
  try {
    const all = searchEl.value.trim() ? await request(API) : students;
    document.getElementById("statStudents").textContent = all.length;
    document.getElementById("statCourses").textContent = new Set(all.map((s) => s.course.toLowerCase())).size;
  } catch (e) { /* stats are non-critical */ }
}

// ---------- Add / edit ----------

function openForm(student) {
  form.reset();
  formError.hidden = true;
  document.getElementById("formTitle").textContent = student ? "Edit student" : "Add student";
  document.getElementById("studentId").value = student ? student.id : "";
  if (student) {
    document.getElementById("name").value = student.name;
    document.getElementById("email").value = student.email;
    document.getElementById("phone").value = student.phone;
    document.getElementById("course").value = student.course;
    document.getElementById("year").value = student.year;
  }
  formDialog.showModal();
  document.getElementById("name").focus();
}

form.addEventListener("submit", async (e) => {
  e.preventDefault();
  formError.hidden = true;

  const id = document.getElementById("studentId").value;
  const payload = {
    name: document.getElementById("name").value.trim(),
    email: document.getElementById("email").value.trim(),
    phone: document.getElementById("phone").value.trim(),
    course: document.getElementById("course").value.trim(),
    year: document.getElementById("year").value,
  };

  saveBtn.disabled = true;
  try {
    await request(id ? `${API}/${id}` : API, {
      method: id ? "PUT" : "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify(payload),
    });
    formDialog.close();
    showToast(id ? "Student updated" : "Student added");
    loadStudents();
  } catch (err) {
    formError.textContent = err.message;
    formError.hidden = false;
  } finally {
    saveBtn.disabled = false;
  }
});

// ---------- Delete ----------

function openDelete(student) {
  pendingDeleteId = student.id;
  document.getElementById("deleteText").textContent =
    `This permanently removes ${student.name} from the register.`;
  deleteDialog.showModal();
}

document.getElementById("deleteConfirm").addEventListener("click", async () => {
  try {
    await request(`${API}/${pendingDeleteId}`, { method: "DELETE" });
    deleteDialog.close();
    showToast("Student deleted");
    loadStudents();
  } catch (err) {
    deleteDialog.close();
    showToast(err.message, true);
  }
});

// ---------- Misc ----------

function showToast(message, isError) {
  toastEl.textContent = message;
  toastEl.className = "toast" + (isError ? " error" : "");
  toastEl.hidden = false;
  clearTimeout(toastTimer);
  toastTimer = setTimeout(() => (toastEl.hidden = true), 2800);
}

document.getElementById("addBtn").addEventListener("click", () => openForm(null));
document.getElementById("cancelBtn").addEventListener("click", () => formDialog.close());
document.getElementById("deleteCancel").addEventListener("click", () => deleteDialog.close());

searchEl.addEventListener("input", () => {
  clearTimeout(searchTimer);
  searchTimer = setTimeout(loadStudents, 250);
});

loadStudents();
