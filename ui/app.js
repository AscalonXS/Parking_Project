const container = document.querySelector(".slots");

let Slots = [
  { num: "01", state: "available", img: "turtle4.png" },
  { num: "02", state: "available", img: "turtle3.png" },
  { num: "03", state: "occupied", img: "turtle2.png" },
  { num: "04", state: "occupied", img: "turtle1.png" },
  { num: "05", state: "reserved", img: "turtle5.png" },
];

function twoDigits(n) {
  return String(n).padStart(2, "0");
}

function syncStatBoxes() {
  const totalEl = document.querySelector(".stat-total");
  const occEl = document.querySelector(".stat-occupied");
  const availEl = document.querySelector(".stat-available");

  if (totalEl) totalEl.textContent = twoDigits(Slots.length);
  if (occEl) {
    occEl.textContent = twoDigits(
      Slots.filter((s) => s.state === "occupied").length,
    );
  }
  if (availEl) {
    availEl.textContent = twoDigits(
      Slots.filter((s) => s.state === "available").length,
    );
  }
}

function renderSlots() {
  if (!container) return;
  container.innerHTML = "";

  for (const s of Slots) {
    const box = document.createElement("div");
    box.className = `slotbox ${s.state}`;
    box.innerHTML = `
      <div>${s.num}</div>
      <img src="${s.img}" alt="Spot ${s.num}" />
      <div>${s.state}</div>
    `;
    container.appendChild(box);
  }

  syncStatBoxes();
}

const LOT_IMAGES = [
  "turtle4.png",
  "turtle3.png",
  "turtle2.png",
  "turtle1.png",
  "turtle5.png",
];

async function loadLots() {
  try {
    let res = await fetch("/api/monitor/status", { credentials: "include" });
    if (res.ok) {
      const data = await res.json();
      const lotsList = Array.isArray(data) ? data : data.lots || [];
      const lot01 =
        lotsList.find((l) => String(l.name) === "01") || lotsList[0];
      const spaces = lot01?.spaces || [];

      if (spaces.length) {
        Slots = spaces.map((sp, i) => {
          const code = sp.spaceId || sp.id || sp.name || twoDigits(i + 1);
          const isTaken = Boolean(sp.taken ?? sp.isTaken ?? sp.is_taken);
          return {
            num: twoDigits(code),
            state: isTaken ? "occupied" : "available",
            img: LOT_IMAGES[i % LOT_IMAGES.length],
          };
        });
        renderSlots();
        return;
      }
    }

    // Fallback to /api/lots if /api/monitor/status requires auth or has no spaces array
    res = await fetch("/api/lots", { credentials: "include" });
    if (!res.ok) {
      console.warn("GET /api/lots status:", res.status);
      return;
    }
    const lotsData = await res.json();
    const list = Array.isArray(lotsData) ? lotsData : lotsData.lots || [];
    const lot01 = list.find((l) => String(l.name) === "01") || list[0];
    if (!lot01) return;

    const total = Number(lot01.total ?? Slots.length);
    const free = Number(lot01.free ?? total);
    const takenCount = Math.max(0, total - free);

    Slots = Array.from({ length: total }, (_, i) => ({
      num: twoDigits(i + 1),
      state: i < takenCount ? "occupied" : "available",
      img: LOT_IMAGES[i % LOT_IMAGES.length],
    }));

    renderSlots();
  } catch (err) {
    console.error("loadLots failed:", err);
  }
}

document.querySelectorAll(".navbar button").forEach((btn) => {
  const label = btn.textContent.trim().toLowerCase();

  if (label === "dashboard") {
    btn.addEventListener("click", () => loadLots());
  } else if (label === "reservation") {
    btn.addEventListener("click", () => {
      document
        .querySelector(".ResCard")
        ?.scrollIntoView({ behavior: "smooth" });
    });
  } else if (label === "demo mode") {
    btn.addEventListener("click", async () => {
      try {
        await fetch("/api/monitor/status", { credentials: "include" });
      } catch (err) {
        console.error("demo mode failed:", err);
      }
      loadLots();
    });
  } else if (label === "logout") {
    btn.addEventListener("click", async () => {
      try {
        await fetch("/api/logout", { method: "POST", credentials: "include" });
      } catch (err) {
        console.error("logout failed:", err);
      }
    });
  }
});

document.querySelector(".ResBtn")?.addEventListener("click", async () => {
  const openSlot = Slots.find((s) => s.state === "available");
  if (!openSlot) return;

  try {
    const res = await fetch("/api/park", {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      credentials: "include",
      body: JSON.stringify({ lot: openSlot.num }),
    });
    const body = await res.text();
    console.log("POST /api/park:", res.status, body);
    if (res.ok) await loadLots();
  } catch (err) {
    console.error("reserve failed:", err);
  }
});

renderSlots();
loadLots();

// to fetch from backend with arduino sensors every 2 seconds
setInterval(() => {
  loadLots();
}, 2000);
