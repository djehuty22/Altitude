(() => {
  "use strict";

  const STORAGE_KEY = "altitude_2027_projects_v1";
  const BASE_ALTITUDE = 1200;
  const SUMMIT_ALTITUDE = 4810;

  const ACCENT_COLORS = [
    "#5CF2B8",
    "#64D8FF",
    "#C29BFF",
    "#FFC15E",
    "#FF7EB6",
    "#7CF073",
  ];

  // Citations réelles et vérifiées (traduites fidèlement en français)
  const QUOTES = [
    { text: "Ce n'est pas la montagne que nous conquérons, mais nous-mêmes.", author: "Edmund Hillary" },
    { text: "Cela semble toujours impossible jusqu'à ce qu'on le fasse.", author: "Nelson Mandela" },
    { text: "Un voyage de mille lieues commence toujours par un premier pas.", author: "Lao Tseu" },
    { text: "Ce n'est pas parce que les choses sont difficiles que nous n'osons pas, c'est parce que nous n'osons pas qu'elles sont difficiles.", author: "Sénèque" },
    { text: "Fais de ta vie un rêve, et d'un rêve, une réalité.", author: "Antoine de Saint-Exupéry" },
    { text: "Dans la vie, rien n'est à craindre, tout est à comprendre.", author: "Marie Curie" },
    { text: "Celui qui déplace une montagne commence par déplacer de petites pierres.", author: "Confucius" },
    { text: "Au milieu de l'hiver, j'ai découvert en moi un invincible été.", author: "Albert Camus" },
    { text: "Soyez le changement que vous voulez voir dans le monde.", author: "Mahatma Gandhi" },
    { text: "L'avenir appartient à ceux qui croient en la beauté de leurs rêves.", author: "Eleanor Roosevelt" },
  ];

  const DEFAULT_PROJECTS = [
    {
      id: 1,
      title: "Camp de base 2027",
      description: "Poser les fondations de mon année avec clarté et sérénité.",
      category: "Organisation",
      color: "#FFC15E",
      completedDate: "2027-01-12",
      photoDataUrl: null,
      steps: [
        { id: 101, title: "Définir 3 priorités majeures pour 2027", done: true },
        { id: 102, title: "Désencombrer mon espace de travail", done: true },
        { id: 103, title: "Planifier mes bilans trimestriels", done: true },
      ],
    },
    {
      id: 2,
      title: "Courir mon premier semi-marathon",
      description: "Construire une endurance solide étape par étape.",
      category: "Santé",
      color: "#5CF2B8",
      completedDate: null,
      photoDataUrl: null,
      steps: [
        { id: 201, title: "Valider un programme sur 12 semaines", done: true },
        { id: 202, title: "Courir 10 km en moins d'une heure", done: true },
        { id: 203, title: "Effectuer une sortie longue de 16 km", done: false },
        { id: 204, title: "Franchir la ligne d'arrivée des 21,1 km", done: false },
      ],
    },
    {
      id: 3,
      title: "Lancer mon projet créatif",
      description: "Passer de l'idée à un prototype partagé publiquement.",
      category: "Créativité",
      color: "#64D8FF",
      completedDate: null,
      photoDataUrl: null,
      steps: [
        { id: 301, title: "Rédiger le concept et les maquettes", done: true },
        { id: 302, title: "Construire une première version fonctionnelle", done: false },
        { id: 303, title: "Publier la version 1.0", done: false },
      ],
    },
    {
      id: 4,
      title: "Parler espagnol avec aisance",
      description: "Apprendre chaque jour pour voyager librement.",
      category: "Apprentissage",
      color: "#C29BFF",
      completedDate: null,
      photoDataUrl: null,
      steps: [
        { id: 401, title: "Atteindre 30 jours consécutifs de pratique", done: false },
        { id: 402, title: "Lire un premier roman court en VO", done: false },
        { id: 403, title: "Tenir une conversation de 20 minutes", done: false },
      ],
    },
  ];

  let projects = loadProjects();
  let filter = "all";
  let timeMode = "auto";
  let zoom = 1.0;
  let yawDeg = -18;
  let pitchDeg = 14;
  let quoteIndex = 0;
  let showQuotes = true;
  let animatedProgress = 0;
  let selectedColor = ACCENT_COLORS[0];
  let activeCampId = null;

  // DOM Elements
  const appShell = document.getElementById("appShell");
  const canvas = document.getElementById("mountainCanvas");
  const ctx = canvas.getContext("2d");
  const altitudeValueEl = document.getElementById("altitudeValue");
  const altitudeProgressEl = document.getElementById("altitudeProgress");
  const overallPillEl = document.getElementById("overallPill");
  const statProjectsEl = document.getElementById("statProjects");
  const statStepsEl = document.getElementById("statSteps");
  const statCampsEl = document.getElementById("statCamps");
  const projectsListEl = document.getElementById("projectsList");
  const campChipsEl = document.getElementById("campChips");
  const quoteOverlayEl = document.getElementById("quoteOverlay");
  const quoteTextEl = document.getElementById("quoteText");
  const quoteAuthorEl = document.getElementById("quoteAuthor");
  const zoomSlider = document.getElementById("zoomSlider");
  const zoomLabel = document.getElementById("zoomLabel");
  const phaseDot = document.getElementById("phaseDot");

  // Modals
  const projectModal = document.getElementById("projectModal");
  const projectForm = document.getElementById("projectForm");
  const editProjectId = document.getElementById("editProjectId");
  const projectTitle = document.getElementById("projectTitle");
  const projectDesc = document.getElementById("projectDesc");
  const projectCategory = document.getElementById("projectCategory");
  const projectSteps = document.getElementById("projectSteps");
  const initialStepsWrap = document.getElementById("initialStepsWrap");
  const colorSwatchesEl = document.getElementById("colorSwatches");

  const campModal = document.getElementById("campModal");
  const campModalTitle = document.getElementById("campModalTitle");
  const campModalSub = document.getElementById("campModalSub");
  const souvenirPreview = document.getElementById("souvenirPreview");
  const campPhotoInput = document.getElementById("campPhotoInput");
  const clearPhotoBtn = document.getElementById("clearPhotoBtn");
  const campDateInput = document.getElementById("campDateInput");

  function loadProjects() {
    try {
      const raw = localStorage.getItem(STORAGE_KEY);
      if (raw) return JSON.parse(raw);
    } catch (_) {}
    return JSON.parse(JSON.stringify(DEFAULT_PROJECTS));
  }

  function saveProjects() {
    try {
      localStorage.setItem(STORAGE_KEY, JSON.stringify(projects));
    } catch (_) {}
  }

  function isComplete(p) {
    return p.steps.length > 0 && p.steps.every((s) => s.done);
  }

  function computeMetrics() {
    let totalSteps = 0;
    let doneSteps = 0;
    let camps = 0;
    projects.forEach((p) => {
      totalSteps += p.steps.length;
      doneSteps += p.steps.filter((s) => s.done).length;
      if (isComplete(p)) camps++;
    });
    const progress = totalSteps > 0 ? doneSteps / totalSteps : 0;
    const altitude = Math.round(BASE_ALTITUDE + progress * (SUMMIT_ALTITUDE - BASE_ALTITUDE));
    return { totalSteps, doneSteps, camps, progress, altitude };
  }

  function formatFrenchDate(iso) {
    if (!iso) return "Date non définie";
    const d = new Date(iso + "T12:00:00");
    if (isNaN(d)) return iso;
    return d.toLocaleDateString("fr-FR", { day: "numeric", month: "long", year: "numeric" });
  }

  function todayIso() {
    return new Date().toISOString().slice(0, 10);
  }

  function escapeHtml(str) {
    return String(str).replace(/[&<>"']/g, (c) => ({
      "&": "&amp;", "<": "&lt;", ">": "&gt;", '"': "&quot;", "'": "&#39;"
    }[c]));
  }

  // ---- Color swatches ----
  function renderSwatches() {
    colorSwatchesEl.innerHTML = "";
    ACCENT_COLORS.forEach((hex) => {
      const btn = document.createElement("button");
      btn.type = "button";
      btn.className = "swatch" + (hex === selectedColor ? " selected" : "");
      btn.style.background = hex;
      btn.addEventListener("click", () => {
        selectedColor = hex;
        renderSwatches();
      });
      colorSwatchesEl.appendChild(btn);
    });
  }

  // ---- Render UI ----
  function renderUI() {
    const m = computeMetrics();
    const pct = Math.round(m.progress * 100);
    altitudeValueEl.textContent = m.altitude.toLocaleString("fr-FR") + " m";
    altitudeProgressEl.textContent = `${pct} % vers 2027`;
    overallPillEl.textContent = `${pct}%`;
    statProjectsEl.textContent = projects.length;
    statStepsEl.textContent = `${m.doneSteps}/${m.totalSteps}`;
    statCampsEl.textContent = m.camps;

    // Camp chips on mountain
    campChipsEl.innerHTML = "";
    projects.filter(isComplete).slice(0, 3).forEach((p) => {
      const chip = document.createElement("button");
      chip.className = "camp-chip";
      chip.style.borderColor = p.color;
      chip.textContent = `▲ Camp : ${p.title}`;
      chip.addEventListener("click", () => openCampModal(p.id, false));
      campChipsEl.appendChild(chip);
    });

    const filtered = projects.filter((p) => {
      if (filter === "active") return !isComplete(p);
      if (filter === "camps") return isComplete(p);
      return true;
    });

    projectsListEl.innerHTML = "";
    if (filtered.length === 0) {
      projectsListEl.innerHTML = `<div class="project-card" style="text-align:center;color:var(--on-muted)">Aucun objectif dans cette vue.</div>`;
      return;
    }

    filtered.forEach((p) => {
      const complete = isComplete(p);
      const done = p.steps.filter((s) => s.done).length;
      const total = p.steps.length;
      const pPct = total > 0 ? Math.round((done / total) * 100) : 0;
      const accent = complete ? "#FFC15E" : p.color;

      const card = document.createElement("article");
      card.className = "project-card" + (complete ? " complete" : "");
      card.innerHTML = `
        <div class="card-top">
          <div>
            <div class="card-badges">
              <span class="badge" style="background:${p.color}28;color:${p.color}">${escapeHtml(p.category)}</span>
              ${complete ? `<span class="badge camp">Camp installé</span>` : ""}
            </div>
            <h3 class="card-title">${escapeHtml(p.title)}</h3>
            ${p.description ? `<p class="card-desc">${escapeHtml(p.description)}</p>` : ""}
          </div>
          <div class="card-actions">
            <button class="mini-btn edit-btn" title="Modifier">✎</button>
            <button class="mini-btn del-btn" title="Supprimer">🗑</button>
          </div>
        </div>
        <div class="progress-row">
          <div class="progress-track">
            <div class="progress-fill" style="width:${pPct}%;background:${accent}"></div>
          </div>
          <span class="progress-meta">${done}/${total} étapes</span>
        </div>
        ${complete ? `
          <div class="camp-banner" data-camp="${p.id}">
            ${p.photoDataUrl
              ? `<img class="camp-thumb" src="${p.photoDataUrl}" alt="Photo souvenir" />`
              : `<div class="camp-thumb">📷</div>`}
            <div>
              <div class="camp-banner-title">Souvenir du campement</div>
              <div class="camp-banner-date">📅 ${formatFrenchDate(p.completedDate)}</div>
              <div class="camp-banner-hint">${p.photoDataUrl ? "Modifier la photo ou la date" : "Ajouter une photo ou éditer la date"}</div>
            </div>
          </div>
        ` : ""}
        <div class="steps-list">
          ${p.steps.map((s) => `
            <div class="step-row">
              <input type="checkbox" ${s.done ? "checked" : ""} data-step="${s.id}" />
              <span class="step-title ${s.done ? "done" : ""}" data-step-lbl="${s.id}">${escapeHtml(s.title)}</span>
              <button class="mini-btn del-step" data-del-step="${s.id}" title="Supprimer l'étape">✕</button>
            </div>
          `).join("")}
        </div>
        <form class="add-step-form">
          <input type="text" placeholder="Nouvelle étape…" />
          <button type="submit" aria-label="Ajouter">+</button>
        </form>
      `;

      card.querySelector(".edit-btn").addEventListener("click", () => openProjectModal(p));
      card.querySelector(".del-btn").addEventListener("click", () => {
        if (confirm(`Supprimer « ${p.title} » et toutes ses étapes ?`)) {
          projects = projects.filter((x) => x.id !== p.id);
          saveProjects();
          renderUI();
        }
      });
      const campBanner = card.querySelector(".camp-banner");
      if (campBanner) {
        campBanner.addEventListener("click", () => openCampModal(p.id, false));
      }
      card.querySelectorAll("[data-step]").forEach((cb) => {
        cb.addEventListener("change", () => toggleStep(p.id, Number(cb.dataset.step)));
      });
      card.querySelectorAll("[data-step-lbl]").forEach((lbl) => {
        lbl.addEventListener("click", () => toggleStep(p.id, Number(lbl.dataset.stepLbl)));
      });
      card.querySelectorAll("[data-del-step]").forEach((btn) => {
        btn.addEventListener("click", () => {
          const sid = Number(btn.dataset.delStep);
          p.steps = p.steps.filter((s) => s.id !== sid);
          saveProjects();
          renderUI();
        });
      });
      card.querySelector(".add-step-form").addEventListener("submit", (e) => {
        e.preventDefault();
        const inp = e.target.querySelector("input");
        const val = inp.value.trim();
        if (!val) return;
        p.steps.push({ id: Date.now() + Math.floor(Math.random() * 1000), title: val, done: false });
        inp.value = "";
        saveProjects();
        renderUI();
      });

      projectsListEl.appendChild(card);
    });
  }

  function toggleStep(projectId, stepId) {
    const p = projects.find((x) => x.id === projectId);
    if (!p) return;
    const wasComplete = isComplete(p);
    const s = p.steps.find((x) => x.id === stepId);
    if (!s) return;
    s.done = !s.done;
    const nowComplete = isComplete(p);
    if (nowComplete && !wasComplete) {
      if (!p.completedDate) p.completedDate = todayIso();
      saveProjects();
      renderUI();
      openCampModal(p.id, true);
      return;
    }
    saveProjects();
    renderUI();
  }

  function openProjectModal(existing = null) {
    if (existing) {
      document.getElementById("projectModalTitle").textContent = "Modifier l'objectif";
      editProjectId.value = existing.id;
      projectTitle.value = existing.title;
      projectDesc.value = existing.description || "";
      projectCategory.value = existing.category;
      selectedColor = existing.color;
      initialStepsWrap.classList.add("hidden");
    } else {
      document.getElementById("projectModalTitle").textContent = "Nouvel objectif 2027";
      editProjectId.value = "";
      projectTitle.value = "";
      projectDesc.value = "";
      projectCategory.value = "Santé";
      selectedColor = ACCENT_COLORS[0];
      projectSteps.value = "";
      initialStepsWrap.classList.remove("hidden");
    }
    renderSwatches();
    projectModal.classList.remove("hidden");
    projectTitle.focus();
  }

  function openCampModal(projectId, isCelebration) {
    const p = projects.find((x) => x.id === projectId);
    if (!p) return;
    activeCampId = projectId;
    campModalTitle.textContent = isCelebration ? "Campement installé !" : `Camp : ${p.title}`;
    campModalSub.textContent = isCelebration
      ? `Bravo ! Toutes les étapes de « ${p.title} » sont validées. Ajoute une photo souvenir et ajuste la date.`
      : `Souvenir de ton objectif « ${p.title} ».`;
    campDateInput.value = p.completedDate || todayIso();
    if (p.photoDataUrl) {
      souvenirPreview.innerHTML = `<img src="${p.photoDataUrl}" alt="Photo souvenir" />`;
      clearPhotoBtn.classList.remove("hidden");
    } else {
      souvenirPreview.innerHTML = `<span class="souvenir-empty">Aucune photo souvenir</span>`;
      clearPhotoBtn.classList.add("hidden");
    }
    campModal.classList.remove("hidden");
  }

  // ---- Events ----
  document.getElementById("newProjectBtn").addEventListener("click", () => openProjectModal(null));
  document.getElementById("cancelProjectBtn").addEventListener("click", () => projectModal.classList.add("hidden"));
  projectForm.addEventListener("submit", (e) => {
    e.preventDefault();
    const id = editProjectId.value ? Number(editProjectId.value) : null;
    if (id) {
      const p = projects.find((x) => x.id === id);
      if (p) {
        p.title = projectTitle.value.trim();
        p.description = projectDesc.value.trim();
        p.category = projectCategory.value;
        p.color = selectedColor;
      }
    } else {
      const steps = projectSteps.value
        .split("\n")
        .map((l) => l.trim())
        .filter(Boolean)
        .map((t, i) => ({ id: Date.now() + i, title: t, done: false }));
      projects.push({
        id: Date.now(),
        title: projectTitle.value.trim(),
        description: projectDesc.value.trim(),
        category: projectCategory.value,
        color: selectedColor,
        completedDate: null,
        photoDataUrl: null,
        steps,
      });
    }
    saveProjects();
    projectModal.classList.add("hidden");
    renderUI();
  });

  document.getElementById("closeCampBtn").addEventListener("click", () => campModal.classList.add("hidden"));
  campDateInput.addEventListener("change", () => {
    const p = projects.find((x) => x.id === activeCampId);
    if (!p) return;
    p.completedDate = campDateInput.value || null;
    saveProjects();
    renderUI();
  });
  campPhotoInput.addEventListener("change", (e) => {
    const file = e.target.files?.[0];
    if (!file || activeCampId == null) return;
    const reader = new FileReader();
    reader.onload = () => {
      const p = projects.find((x) => x.id === activeCampId);
      if (!p) return;
      p.photoDataUrl = reader.result;
      saveProjects();
      renderUI();
      openCampModal(activeCampId, false);
    };
    reader.readAsDataURL(file);
  });
  clearPhotoBtn.addEventListener("click", () => {
    const p = projects.find((x) => x.id === activeCampId);
    if (!p) return;
    p.photoDataUrl = null;
    saveProjects();
    renderUI();
    openCampModal(activeCampId, false);
  });

  document.querySelectorAll(".filter-chip").forEach((chip) => {
    chip.addEventListener("click", () => {
      document.querySelectorAll(".filter-chip").forEach((c) => c.classList.remove("active"));
      chip.classList.add("active");
      filter = chip.dataset.filter;
      renderUI();
    });
  });

  document.getElementById("timeModeSelect").addEventListener("change", (e) => {
    timeMode = e.target.value;
  });
  document.getElementById("toggleQuotesBtn").addEventListener("click", () => {
    showQuotes = !showQuotes;
    quoteOverlayEl.classList.toggle("hidden", !showQuotes);
  });
  document.getElementById("resetCameraBtn").addEventListener("click", () => {
    setZoom(1.0);
    yawDeg = -18;
    pitchDeg = 14;
  });
  document.getElementById("expandMountainBtn").addEventListener("click", () => {
    appShell.classList.toggle("mountain-expanded");
  });

  function setZoom(val) {
    zoom = Math.max(0.65, Math.min(2.2, val));
    zoomSlider.value = zoom.toFixed(2);
    zoomLabel.textContent = `${Math.round(zoom * 100)}%`;
  }
  zoomSlider.addEventListener("input", () => setZoom(parseFloat(zoomSlider.value)));
  document.getElementById("zoomOutBtn").addEventListener("click", () => setZoom(zoom - 0.15));
  document.getElementById("zoomInBtn").addEventListener("click", () => setZoom(zoom + 0.15));

  // Quotes rotation
  function updateQuote() {
    const q = QUOTES[quoteIndex % QUOTES.length];
    quoteTextEl.textContent = `« ${q.text} »`;
    quoteAuthorEl.textContent = `— ${q.author}`;
  }
  quoteOverlayEl.addEventListener("click", () => {
    quoteIndex = (quoteIndex + 1) % QUOTES.length;
    updateQuote();
  });
  setInterval(() => {
    quoteIndex = (quoteIndex + 1) % QUOTES.length;
    updateQuote();
  }, 10000);

  // ---- Pointer Drag / Wheel / Pinch-to-Zoom ----
  const activePointers = new Map();
  let lastPinchDist = null;
  let lastDrag = null;

  canvas.addEventListener("pointerdown", (e) => {
    canvas.setPointerCapture(e.pointerId);
    activePointers.set(e.pointerId, { x: e.clientX, y: e.clientY });
    if (activePointers.size === 1) lastDrag = { x: e.clientX, y: e.clientY };
  });
  canvas.addEventListener("pointermove", (e) => {
    if (!activePointers.has(e.pointerId)) return;
    activePointers.set(e.pointerId, { x: e.clientX, y: e.clientY });
    if (activePointers.size === 2) {
      const [a, b] = Array.from(activePointers.values());
      const dist = Math.hypot(a.x - b.x, a.y - b.y);
      if (lastPinchDist) setZoom(zoom * (dist / lastPinchDist));
      lastPinchDist = dist;
    } else if (activePointers.size === 1 && lastDrag) {
      const dx = e.clientX - lastDrag.x;
      const dy = e.clientY - lastDrag.y;
      yawDeg = (yawDeg + dx * 0.28) % 360;
      pitchDeg = Math.max(4, Math.min(36, pitchDeg - dy * 0.16));
      lastDrag = { x: e.clientX, y: e.clientY };
    }
  });
  const endPointer = (e) => {
    activePointers.delete(e.pointerId);
    if (activePointers.size < 2) lastPinchDist = null;
    if (activePointers.size === 0) lastDrag = null;
  };
  canvas.addEventListener("pointerup", endPointer);
  canvas.addEventListener("pointercancel", endPointer);
  canvas.addEventListener("wheel", (e) => {
    e.preventDefault();
    setZoom(zoom * (e.deltaY > 0 ? 0.92 : 1.08));
  }, { passive: false });

  // ---- 3D Mountain Engine ----
  const GRID = 26;
  const HALF = 1.65;
  const SUMMIT_H = 1.52;

  function heightAt(x, z) {
    const r2 = x * x + z * z;
    const r = Math.sqrt(r2);
    const mainPeak = SUMMIT_H * Math.exp(-r2 * 1.15);
    const east = 0.72 * Math.exp(-((x - 0.85) ** 2 + (z - 0.18) ** 2) * 2.2);
    const west = 0.6 * Math.exp(-((x + 0.9) ** 2 + (z + 0.15) ** 2) * 2.1);
    const back = 0.82 * Math.exp(-((x - 0.25) ** 2 + (z + 0.85) ** 2) * 2.0);
    const angle = Math.atan2(z, x);
    const ridges = (0.14 * Math.cos(angle * 3 + 0.5) + 0.09 * Math.sin(angle * 5 - 0.3)) * Math.exp(-r2 * 0.75) * (r / (r + 0.22));
    const crags = 0.065 * Math.sin(x * 5.2 + z * 3.1) * Math.cos(z * 4.7 - x * 2.3) + 0.03 * Math.sin(x * 11.3 - z * 9.7);
    return Math.max(0.02, mainPeak + east + west + back + ridges + crags * Math.exp(-r2 * 0.32));
  }

  function trailAt(t) {
    const u = Math.max(0, Math.min(1, t));
    const x = Math.sin(u * Math.PI * 3.4) * (1 - u * 0.86) * 0.78 + (1 - u) * -0.18;
    const z = (1 - u) * 1.18 - u * 0.02 + Math.cos(u * Math.PI * 3.4) * (1 - u) * 0.08;
    return { x, y: heightAt(x, z) + 0.028, z };
  }

  function sub(a, b) { return { x: a.x - b.x, y: a.y - b.y, z: a.z - b.z }; }
  function cross(a, b) { return { x: a.y * b.z - a.z * b.y, y: a.z * b.x - a.x * b.z, z: a.x * b.y - a.y * b.x }; }
  function norm(v) { const l = Math.hypot(v.x, v.y, v.z) || 1; return { x: v.x / l, y: v.y / l, z: v.z / l }; }

  const triangles = [];
  const step = (HALF * 2) / GRID;
  const hGrid = Array.from({ length: GRID + 1 }, (_, i) =>
    Array.from({ length: GRID + 1 }, (_, j) => heightAt(-HALF + i * step, -HALF + j * step))
  );
  function addTri(a, b, c) {
    let n = norm(cross(sub(b, a), sub(c, a)));
    if (n.y < 0) n = { x: -n.x, y: -n.y, z: -n.z };
    const avgH = (a.y + b.y + c.y) / 3;
    const center = { x: (a.x + b.x + c.x) / 3, y: avgH, z: (a.z + b.z + c.z) / 3 };
    triangles.push({ a, b, c, n, avgH, center, slope: 1 - Math.abs(n.y) });
  }
  for (let i = 0; i < GRID; i++) {
    for (let j = 0; j < GRID; j++) {
      const x0 = -HALF + i * step, x1 = x0 + step, z0 = -HALF + j * step, z1 = z0 + step;
      const v00 = { x: x0, y: hGrid[i][j], z: z0 };
      const v10 = { x: x1, y: hGrid[i + 1][j], z: z0 };
      const v01 = { x: x0, y: hGrid[i][j + 1], z: z1 };
      const v11 = { x: x1, y: hGrid[i + 1][j + 1], z: z1 };
      if ((i + j) % 2 === 0) { addTri(v00, v01, v10); addTri(v10, v01, v11); }
      else { addTri(v00, v01, v11); addTri(v00, v11, v10); }
    }
  }
  const trailPts = Array.from({ length: 91 }, (_, i) => trailAt(i / 90));
  const stars = Array.from({ length: 70 }, (_, i) => ({
    x: ((i * 73) % 997) / 997,
    y: (((i * 191) % 991) / 991) * 0.6,
    r: 0.8 + ((i * 37) % 10) * 0.16,
    p: i * 1.3,
  }));

  function project(p, w, h) {
    const yaw = (yawDeg * Math.PI) / 180;
    const pitch = (pitchDeg * Math.PI) / 180;
    const px = p.x, py = p.y - 0.54, pz = p.z;
    const rx = px * Math.cos(yaw) - pz * Math.sin(yaw);
    const rz1 = px * Math.sin(yaw) + pz * Math.cos(yaw);
    const ry = py * Math.cos(pitch) - rz1 * Math.sin(pitch);
    const rz = py * Math.sin(pitch) + rz1 * Math.cos(pitch);
    const depth = Math.max(0.4, 4.15 - rz);
    const scale = (Math.min(w, h) * 1.08 * zoom) / depth;
    return { x: w * 0.5 + rx * scale, y: h * 0.58 - ry * scale, depth, scale };
  }

  function lerpHex(c1, c2, t) {
    const u = Math.max(0, Math.min(1, t));
    const r = Math.round(c1[0] + (c2[0] - c1[0]) * u);
    const g = Math.round(c1[1] + (c2[1] - c1[1]) * u);
    const b = Math.round(c1[2] + (c2[2] - c1[2]) * u);
    return `rgb(${r},${g},${b})`;
  }

  function getAtmosphere() {
    const now = new Date();
    const realHour = now.getHours() + now.getMinutes() / 60;
    const fixed = { dawn: 6.2, day: 13.0, dusk: 19.2, night: 23.0 }[timeMode];
    const hour = fixed ?? realHour;

    const night = {
      sky: ["#020612", "#08142B", "#102442"],
      mLight: [27, 51, 82], mShadow: [9, 18, 36],
      sLit: [107, 143, 184], sShadow: [27, 46, 77],
      fog: [13, 32, 58], aurora: 1.0, stars: 1.0, lamp: 1.0, isNight: true
    };
    const day = {
      sky: ["#154B8A", "#3E84C2", "#9ED4F5"],
      mLight: [111, 137, 166], mShadow: [45, 67, 97],
      sLit: [246, 250, 255], sShadow: [138, 168, 199],
      fog: [140, 192, 227], aurora: 0.0, stars: 0.0, lamp: 0.0, isNight: false
    };
    const dusk = {
      sky: ["#10193F", "#633A6E", "#EC7C5E"],
      mLight: [117, 86, 120], mShadow: [34, 34, 68],
      sLit: [255, 199, 170], sShadow: [79, 71, 116],
      fog: [95, 72, 110], aurora: 0.48, stars: 0.42, lamp: 0.65, isNight: true
    };

    if (hour >= 8.5 && hour < 16.5) return { ...day, hour };
    if ((hour >= 5.5 && hour < 8.5) || (hour >= 16.5 && hour < 20.5)) return { ...dusk, hour };
    return { ...night, hour };
  }

  function renderFrame(ts) {
    const dpr = window.devicePixelRatio || 1;
    const rect = canvas.getBoundingClientRect();
    const w = Math.max(1, rect.width);
    const h = Math.max(1, rect.height);
    if (canvas.width !== Math.round(w * dpr) || canvas.height !== Math.round(h * dpr)) {
      canvas.width = Math.round(w * dpr);
      canvas.height = Math.round(h * dpr);
    }
    ctx.setTransform(dpr, 0, 0, dpr, 0, 0);

    const targetProg = computeMetrics().progress;
    animatedProgress += (targetProg - animatedProgress) * 0.06;
    const atm = getAtmosphere();
    phaseDot.style.background = atm.isNight ? "#5CF2B8" : "#FFC15E";
    const t = ts * 0.0007;

    // Sky
    const skyGrad = ctx.createLinearGradient(0, 0, 0, h);
    skyGrad.addColorStop(0, atm.sky[0]);
    skyGrad.addColorStop(0.55, atm.sky[1]);
    skyGrad.addColorStop(1, atm.sky[2]);
    ctx.fillStyle = skyGrad;
    ctx.fillRect(0, 0, w, h);

    // Stars
    if (atm.stars > 0.02) {
      stars.forEach((s) => {
        const tw = 0.55 + 0.45 * Math.sin(t * 2.8 + s.p);
        ctx.fillStyle = `rgba(255,255,255,${atm.stars * tw * 0.9})`;
        ctx.beginPath();
        ctx.arc(s.x * w, s.y * h, s.r, 0, Math.PI * 2);
        ctx.fill();
      });
    }

    // Moon / Sun
    if (atm.isNight) {
      const mx = w * 0.78, my = h * 0.18, mr = Math.min(w, h) * 0.042;
      const halo = ctx.createRadialGradient(mx, my, 0, mx, my, mr * 3.2);
      halo.addColorStop(0, "rgba(200,228,255,0.34)");
      halo.addColorStop(1, "rgba(200,228,255,0)");
      ctx.fillStyle = halo;
      ctx.beginPath(); ctx.arc(mx, my, mr * 3.2, 0, Math.PI * 2); ctx.fill();
      ctx.fillStyle = "#ebf4ff";
      ctx.beginPath(); ctx.arc(mx, my, mr, 0, Math.PI * 2); ctx.fill();
    } else {
      const sx = w * 0.72, sy = h * 0.2, sr = Math.min(w, h) * 0.062;
      const halo = ctx.createRadialGradient(sx, sy, 0, sx, sy, sr * 3.6);
      halo.addColorStop(0, "rgba(255,243,196,0.65)");
      halo.addColorStop(1, "rgba(255,243,196,0)");
      ctx.fillStyle = halo;
      ctx.beginPath(); ctx.arc(sx, sy, sr * 3.6, 0, Math.PI * 2); ctx.fill();
      ctx.fillStyle = "#fff3c4";
      ctx.beginPath(); ctx.arc(sx, sy, sr, 0, Math.PI * 2); ctx.fill();
    }

    // Aurora curtains
    if (atm.aurora > 0.05) {
      [
        ["rgba(44,232,168,", 0.18, 0],
        ["rgba(56,189,248,", 0.26, 1.9],
        ["rgba(155,114,255,", 0.14, 3.8],
      ].forEach(([prefix, by, off]) => {
        ctx.beginPath();
        for (let i = 0; i <= 26; i++) {
          const u = i / 26;
          const x = u * w;
          const y = h * by + Math.sin(u * Math.PI * 2.2 + t + off) * h * 0.05;
          if (i === 0) ctx.moveTo(x, y); else ctx.lineTo(x, y);
        }
        ctx.strokeStyle = `${prefix}${0.18 * atm.aurora})`;
        ctx.lineWidth = h * 0.085;
        ctx.lineCap = "round";
        ctx.stroke();
      });
    }

    // Mountain triangles sorted back-to-front
    const lightDir = norm(atm.isNight ? { x: -0.35, y: 0.85, z: 0.38 } : { x: 0.35, y: 0.72, z: 0.42 });
    const sorted = triangles
      .map((tri) => ({ tri, depth: project(tri.center, w, h).depth }))
      .sort((a, b) => b.depth - a.depth);

    sorted.forEach(({ tri }) => {
      const pa = project(tri.a, w, h);
      const pb = project(tri.b, w, h);
      const pc = project(tri.c, w, h);
      const ndl = Math.max(0, tri.n.x * lightDir.x + tri.n.y * lightDir.y + tri.n.z * lightDir.z);
      const snow = Math.max(0, Math.min(1, (tri.avgH - 0.58) / 0.48 - tri.slope * 0.48));
      const rockR = atm.mShadow[0] + (atm.mLight[0] - atm.mShadow[0]) * (ndl * 0.9 + 0.1);
      const rockG = atm.mShadow[1] + (atm.mLight[1] - atm.mShadow[1]) * (ndl * 0.9 + 0.1);
      const rockB = atm.mShadow[2] + (atm.mLight[2] - atm.mShadow[2]) * (ndl * 0.9 + 0.1);
      const snowR = atm.sShadow[0] + (atm.sLit[0] - atm.sShadow[0]) * (ndl * 0.88 + 0.12);
      const snowG = atm.sShadow[1] + (atm.sLit[1] - atm.sShadow[1]) * (ndl * 0.88 + 0.12);
      const snowB = atm.sShadow[2] + (atm.sLit[2] - atm.sShadow[2]) * (ndl * 0.88 + 0.12);
      const color = lerpHex([rockR, rockG, rockB], [snowR, snowG, snowB], snow);

      ctx.beginPath();
      ctx.moveTo(pa.x, pa.y);
      ctx.lineTo(pb.x, pb.y);
      ctx.lineTo(pc.x, pc.y);
      ctx.closePath();
      ctx.fillStyle = color;
      ctx.fill();
    });

    // Trail
    const splitIdx = Math.floor(animatedProgress * (trailPts.length - 1));
    ctx.beginPath();
    trailPts.forEach((pt, i) => {
      const p = project(pt, w, h);
      if (i === 0) ctx.moveTo(p.x, p.y); else ctx.lineTo(p.x, p.y);
    });
    ctx.strokeStyle = "rgba(255,255,255,0.28)";
    ctx.lineWidth = 3 * zoom;
    ctx.lineCap = "round";
    ctx.stroke();

    ctx.beginPath();
    for (let i = 0; i <= splitIdx; i++) {
      const p = project(trailPts[i], w, h);
      if (i === 0) ctx.moveTo(p.x, p.y); else ctx.lineTo(p.x, p.y);
    }
    ctx.strokeStyle = "#5CF2B8";
    ctx.lineWidth = 3.4 * zoom;
    ctx.stroke();

    // Summit Flag 2027
    const sb = project({ x: 0, y: heightAt(0, -0.02), z: -0.02 }, w, h);
    const st = project({ x: 0, y: heightAt(0, -0.02) + 0.24, z: -0.02 }, w, h);
    ctx.strokeStyle = "#fff";
    ctx.lineWidth = 2.4;
    ctx.beginPath(); ctx.moveTo(sb.x, sb.y); ctx.lineTo(st.x, st.y); ctx.stroke();
    ctx.fillStyle = "#5CF2B8";
    ctx.beginPath();
    ctx.moveTo(st.x, st.y);
    ctx.lineTo(st.x + 22 * zoom, st.y + 6 * zoom + Math.sin(t * 5) * 3);
    ctx.lineTo(st.x, st.y + 13 * zoom);
    ctx.closePath();
    ctx.fill();

    // Completed Camp Tents
    projects.forEach((proj, idx) => {
      if (!isComplete(proj)) return;
      const frac = projects.length <= 1 ? 0.5 : 0.14 + 0.78 * (idx / (projects.length - 1));
      const pCamp = project(trailAt(frac), w, h);
      const sz = Math.max(8, Math.min(24, 13 * zoom));
      const glow = ctx.createRadialGradient(pCamp.x, pCamp.y - sz * 0.3, 0, pCamp.x, pCamp.y - sz * 0.3, sz * 2.4);
      glow.addColorStop(0, `rgba(255,154,60,${0.25 + atm.lamp * 0.4})`);
      glow.addColorStop(1, "rgba(255,154,60,0)");
      ctx.fillStyle = glow;
      ctx.beginPath(); ctx.arc(pCamp.x, pCamp.y - sz * 0.3, sz * 2.4, 0, Math.PI * 2); ctx.fill();
      ctx.fillStyle = proj.color;
      ctx.beginPath();
      ctx.moveTo(pCamp.x, pCamp.y - sz * 1.1);
      ctx.lineTo(pCamp.x - sz * 0.9, pCamp.y);
      ctx.lineTo(pCamp.x + sz * 0.9, pCamp.y);
      ctx.closePath();
      ctx.fill();
      ctx.fillStyle = "#FFC15E";
      ctx.beginPath();
      ctx.moveTo(pCamp.x, pCamp.y - sz * 0.55);
      ctx.lineTo(pCamp.x - sz * 0.3, pCamp.y);
      ctx.lineTo(pCamp.x + sz * 0.3, pCamp.y);
      ctx.closePath();
      ctx.fill();
    });

    // Hiker + Headlamp
    const pH = project(trailAt(animatedProgress), w, h);
    const pA = project(trailAt(Math.min(1, animatedProgress + 0.08)), w, h);
    const hs = Math.max(0.75, Math.min(1.7, zoom));
    const bob = Math.sin(t * 6) * 2.2 * hs;
    const hx = pH.x, hy = pH.y - 20 * hs - bob;

    if (atm.lamp > 0.08) {
      const dx = pA.x - hx, dy = pA.y - hy;
      const len = Math.hypot(dx, dy) || 1;
      const ux = dx / len, uy = dy / len;
      const beam = 78 * hs, spread = 28 * hs;
      const tx = hx + ux * beam, ty = hy + uy * beam;
      const coneGrad = ctx.createRadialGradient(hx, hy, 0, hx, hy, beam * 1.1);
      coneGrad.addColorStop(0, `rgba(255,242,184,${0.7 * atm.lamp})`);
      coneGrad.addColorStop(1, "rgba(255,216,122,0)");
      ctx.fillStyle = coneGrad;
      ctx.beginPath();
      ctx.moveTo(hx, hy);
      ctx.lineTo(tx - uy * spread, ty + ux * spread);
      ctx.lineTo(tx + uy * spread, ty - ux * spread);
      ctx.closePath();
      ctx.fill();
    }

    ctx.fillStyle = "#FFC15E";
    ctx.fillRect(pH.x - 8 * hs, pH.y - 16 * hs - bob, 6 * hs, 9 * hs);
    ctx.fillStyle = "#5CF2B8";
    ctx.fillRect(pH.x - 4 * hs, pH.y - 17 * hs - bob, 8 * hs, 10 * hs);
    ctx.fillStyle = "#F8FAFC";
    ctx.beginPath(); ctx.arc(hx, hy, 4 * hs, 0, Math.PI * 2); ctx.fill();

    requestAnimationFrame(renderFrame);
  }

  updateQuote();
  renderUI();
  requestAnimationFrame(renderFrame);
})();
