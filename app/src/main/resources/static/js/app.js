(function () {
  const $ = function (id) { return document.getElementById(id); };
  const API = "/api/employees";
  const money = new Intl.NumberFormat("en-IN", { style: "currency", currency: "INR", maximumFractionDigits: 0 });
  const dateFmt = new Intl.DateTimeFormat("en-IN", { day: "numeric", month: "short", year: "numeric" });
  const reduceMotion = window.matchMedia("(prefers-reduced-motion: reduce)").matches;
  const finePointer = window.matchMedia("(hover: hover) and (pointer: fine)").matches;

  const grid = $("grid"), empty = $("empty"), statusEl = $("status");
  const formDialog = $("formDialog"), deleteDialog = $("deleteDialog");
  const form = $("empForm");
  let pendingDelete = null;

  function esc(value) {
    const d = document.createElement("div");
    d.textContent = value == null ? "" : String(value);
    return d.innerHTML;
  }

  function initials(e) {
    return ((e.firstName || "?")[0] + (e.lastName || "")[0]).toUpperCase();
  }

  function toast(message, isError) {
    const t = $("toast");
    t.textContent = message;
    t.classList.toggle("error", !!isError);
    t.classList.add("show");
    clearTimeout(toast.timer);
    toast.timer = setTimeout(function () { t.classList.remove("show"); }, 2800);
  }

  async function request(url, options) {
    const res = await (window.secureFetch ? window.secureFetch(url, options) : fetch(url, options));
    if (res.status === 204) return null;
    const data = await res.json().catch(function () { return {}; });
    if (!res.ok) {
      const err = new Error(data.message || "Something went wrong. Try again.");
      err.fields = data.fields || null;
      throw err;
    }
    return data;
  }

  /* ---------- Rendering ---------- */
  function cardHtml(e) {
    const color = window.EMS.deptColor(e.department);
    return '<article class="card tilt" data-id="' + e.id + '">' +
      '<div class="card-head">' +
        '<div class="avatar" style="background:' + color + '">' + esc(initials(e)) + '</div>' +
        '<div><h3 class="name">' + esc(e.firstName + " " + e.lastName) + '</h3>' +
        '<p class="title">' + esc(e.jobTitle) + '</p></div>' +
      '</div>' +
      '<span class="chip"><span class="dot" style="background:' + color + '"></span>' + esc(e.department) + '</span>' +
      '<dl class="meta">' +
        '<div><dt>Email</dt><dd><a href="mailto:' + esc(e.email) + '">' + esc(e.email) + '</a></dd></div>' +
        '<div><dt>Salary</dt><dd>' + money.format(e.salary) + '</dd></div>' +
        '<div><dt>Joined</dt><dd>' + dateFmt.format(new Date(e.joinDate + "T00:00:00")) + '</dd></div>' +
      '</dl>' +
      '<div class="card-actions">' +
        '<button class="btn btn-ghost btn-small" data-action="edit" aria-label="Edit ' + esc(e.firstName) + '">Edit</button>' +
        '<button class="btn btn-ghost btn-small" data-action="delete" aria-label="Delete ' + esc(e.firstName) + '">Delete</button>' +
      '</div>' +
    '</article>';
  }

  let current = [];

  async function loadEmployees() {
    const params = new URLSearchParams();
    const q = $("search").value.trim();
    const dept = $("deptFilter").value;
    if (q) params.set("q", q);
    if (dept) params.set("department", dept);

    try {
      current = await request(API + "?" + params.toString());
      grid.innerHTML = current.map(cardHtml).join("");
      empty.hidden = current.length > 0;
      statusEl.textContent = current.length + (current.length === 1 ? " employee shown" : " employees shown");
    } catch (err) {
      statusEl.textContent = "Could not load employees. " + err.message;
    }
  }

  function countUp(el, target, formatter) {
    if (reduceMotion) { el.textContent = formatter(target); return; }
    const start = performance.now(), dur = 600;
    (function tick(now) {
      const p = Math.min((now - start) / dur, 1);
      el.textContent = formatter(Math.round(target * (1 - Math.pow(1 - p, 3))));
      if (p < 1) requestAnimationFrame(tick);
    })(start);
  }

  async function loadStats() {
    try {
      const s = await request(API + "/stats");
      countUp($("statTotal"), s.totalEmployees, String);
      countUp($("statDepts"), s.departments, String);
      countUp($("statAvg"), Number(s.averageSalary), function (v) { return money.format(v); });

      const select = $("deptFilter"), chosen = select.value;
      select.innerHTML = '<option value="">All departments</option>' +
        Object.keys(s.byDepartment).map(function (d) {
          return '<option value="' + esc(d) + '">' + esc(d) + ' (' + s.byDepartment[d] + ')</option>';
        }).join("");
      select.value = chosen;
    } catch (e) { /* stats are optional */ }
  }

  async function refreshScene() {
    try {
      const all = await request(API);
      window.EMS.updateScene(all);
    } catch (e) { /* scene is decorative */ }
  }

  async function refreshAll() {
    await Promise.all([loadEmployees(), loadStats(), refreshScene()]);
  }

  /* ---------- Form ---------- */
  function clearErrors() {
    form.querySelectorAll(".err").forEach(function (el) { el.textContent = ""; });
    form.querySelectorAll("input").forEach(function (el) { el.removeAttribute("aria-invalid"); });
    $("formError").textContent = "";
  }

  function showFieldErrors(fields) {
    Object.keys(fields || {}).forEach(function (name) {
      const msg = form.querySelector('.err[data-for="' + name + '"]');
      const input = form.elements[name];
      if (msg) msg.textContent = fields[name];
      if (input) input.setAttribute("aria-invalid", "true");
    });
  }

  function openForm(employee) {
    clearErrors();
    form.reset();
    $("formTitle").textContent = employee ? "Edit employee" : "Add employee";
    $("empId").value = employee ? employee.id : "";
    if (employee) {
      ["firstName", "lastName", "email", "department", "jobTitle", "salary", "joinDate"].forEach(function (k) {
        form.elements[k].value = employee[k];
      });
    } else {
      form.elements.joinDate.value = new Date().toISOString().slice(0, 10);
    }
    formDialog.showModal();
    form.elements.firstName.focus();
  }

  form.addEventListener("submit", async function (ev) {
    ev.preventDefault();
    clearErrors();
    const id = $("empId").value;
    const payload = {
      firstName: form.elements.firstName.value.trim(),
      lastName: form.elements.lastName.value.trim(),
      email: form.elements.email.value.trim(),
      department: form.elements.department.value.trim(),
      jobTitle: form.elements.jobTitle.value.trim(),
      salary: form.elements.salary.value === "" ? null : Number(form.elements.salary.value),
      joinDate: form.elements.joinDate.value || null
    };

    $("saveBtn").disabled = true;
    try {
      await request(id ? API + "/" + id : API, {
        method: id ? "PUT" : "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify(payload)
      });
      formDialog.close();
      toast(id ? "Employee updated" : "Employee added");
      await refreshAll();
    } catch (err) {
      if (err.fields) showFieldErrors(err.fields);
      $("formError").textContent = err.message;
    } finally {
      $("saveBtn").disabled = false;
    }
  });

  /* ---------- Events ---------- */
  $("addBtn").addEventListener("click", function () { openForm(null); });
  $("emptyAdd").addEventListener("click", function () { openForm(null); });
  $("cancelBtn").addEventListener("click", function () { formDialog.close(); });

  grid.addEventListener("click", function (ev) {
    const btn = ev.target.closest("button[data-action]");
    if (!btn) return;
    const id = Number(btn.closest(".card").dataset.id);
    const emp = current.find(function (e) { return e.id === id; });
    if (!emp) return;
    if (btn.dataset.action === "edit") {
      openForm(emp);
    } else {
      pendingDelete = emp;
      $("deleteText").textContent = emp.firstName + " " + emp.lastName + " will be removed from the team. This cannot be undone.";
      deleteDialog.showModal();
    }
  });

  $("deleteCancel").addEventListener("click", function () { deleteDialog.close(); });
  $("deleteConfirm").addEventListener("click", async function () {
    if (!pendingDelete) return;
    try {
      await request(API + "/" + pendingDelete.id, { method: "DELETE" });
      deleteDialog.close();
      toast("Employee deleted");
      await refreshAll();
    } catch (err) {
      deleteDialog.close();
      toast(err.message, true);
    }
  });

  [formDialog, deleteDialog].forEach(function (d) {
    d.addEventListener("click", function (ev) { if (ev.target === d) d.close(); });
  });

  let timer;
  $("search").addEventListener("input", function () {
    clearTimeout(timer);
    timer = setTimeout(loadEmployees, 250);
  });
  $("deptFilter").addEventListener("change", loadEmployees);

  /* ---------- 3D tilt (mouse only, respects reduced motion) ---------- */
  if (finePointer && !reduceMotion) {
    document.addEventListener("pointermove", function (ev) {
      const el = ev.target.closest && ev.target.closest(".tilt");
      document.querySelectorAll(".tilt.is-tilting").forEach(function (t) {
        if (t !== el) { t.classList.remove("is-tilting"); t.style.transform = ""; }
      });
      if (!el) return;
      const r = el.getBoundingClientRect();
      const x = (ev.clientX - r.left) / r.width - 0.5;
      const y = (ev.clientY - r.top) / r.height - 0.5;
      el.classList.add("is-tilting");
      el.style.transform = "rotateX(" + (-y * 9).toFixed(2) + "deg) rotateY(" + (x * 11).toFixed(2) + "deg) translateZ(6px)";
    });
    document.addEventListener("pointerleave", function () {
      document.querySelectorAll(".tilt.is-tilting").forEach(function (t) {
        t.classList.remove("is-tilting"); t.style.transform = "";
      });
    });
  }

  refreshAll();
})();
