(function () {
  const cfg = window.APP_CONFIG;
  const API = cfg.BFF_BASE_URL;
  let events = [];
  let selectedEvent = null;
  let accessToken = null;
  let msalInstance = null;

  const $ = (id) => document.getElementById(id);
  const fmtCLP = (n) => "$" + Number(n || 0).toLocaleString("es-CL");
  const fmtDate = (iso) => {
    if (!iso) return "—";
    return new Date(iso).toLocaleString("es-CL", { dateStyle: "medium", timeStyle: "short" });
  };

  function showMsg(text, isErr = false) {
    const el = $("statusBanner");
    el.textContent = text;
    el.className = "status-banner show" + (isErr ? " err" : "");
  }

  function authHeaders(extra = {}) {
    const h = { ...extra };
    if (accessToken) h["Authorization"] = "Bearer " + accessToken;
    return h;
  }

  async function initAzureAuth() {
    if (!cfg.AZURE_AD.enabled || !window.msal) {
      $("authBadge").textContent = "Modo Demo Local";
      $("authBtn").textContent = "Azure AD (desactivado en config.js)";
      $("authBtn").onclick = () => showMsg("Activa AZURE_AD.enabled=true en frontend/config.js con tu Client ID y Tenant ID de Microsoft Entra ID.");
      return;
    }

    msalInstance = new window.msal.PublicClientApplication({
      auth: {
        clientId: cfg.AZURE_AD.clientId,
        authority: "https://login.microsoftonline.com/" + cfg.AZURE_AD.tenantId,
        redirectUri: cfg.AZURE_AD.redirectUri
      },
      cache: { cacheLocation: "sessionStorage" }
    });

    await msalInstance.initialize();
    const accounts = msalInstance.getAllAccounts();
    if (accounts.length > 0) {
      await acquireToken(accounts[0]);
    }

    $("authBtn").onclick = async () => {
      if (accessToken) {
        await msalInstance.logoutPopup();
        accessToken = null;
        $("authBadge").textContent = "Sin sesion";
        $("authBtn").textContent = "Iniciar sesion Azure AD";
        return;
      }
      const res = await msalInstance.loginPopup({ scopes: cfg.AZURE_AD.scopes });
      await acquireToken(res.account);
    };
  }

  async function acquireToken(account) {
    const tok = await msalInstance.acquireTokenSilent({
      scopes: cfg.AZURE_AD.scopes,
      account
    });
    accessToken = tok.accessToken;
    $("authBadge").textContent = account.username;
    $("authBtn").textContent = "Cerrar sesion";
    $("buyerEmail").value = account.username;
  }

  async function loadEvents() {
    try {
      const res = await fetch(`${API}/events`, { headers: authHeaders() });
      if (!res.ok) throw new Error(`HTTP ${res.status}`);
      events = await res.json();
      renderEvents();
    } catch (e) {
      showMsg(`No se pudo conectar al BFF (${API}/events): ${e.message}`, true);
    }
  }

  async function loadQueueStatus() {
    try {
      const res = await fetch(`${API}/queue/status`, { headers: authHeaders() });
      if (!res.ok) return;
      const data = await res.json();
      $("queueBadge").textContent = `Cola: ${data.pendingMessages} pendientes`;
    } catch (_) {}
  }

  async function loadOrders() {
    try {
      const res = await fetch(`${API}/orders`, { headers: authHeaders() });
      if (!res.ok) return;
      const orders = await res.json();
      const body = $("ordersBody");
      if (!orders.length) {
        body.innerHTML = '<tr><td colspan="8" style="color:var(--muted);">Sin ordenes registradas todavia.</td></tr>';
        return;
      }
      body.innerHTML = orders.map((o) => {
        const receiptHref = o.comprobanteUrl && o.comprobanteUrl.startsWith("http")
          ? o.comprobanteUrl
          : `${API}/orders/${o.orderId}/receipt`;
        return `
          <tr>
            <td>${o.orderId}</td>
            <td>${escapeHtml(o.nombreEvento)}</td>
            <td>${escapeHtml(o.compradorEmail || "—")}</td>
            <td>${o.cantidad}</td>
            <td>${fmtCLP(o.precioUnitario)}</td>
            <td><strong>${fmtCLP(o.total)}</strong></td>
            <td>${escapeHtml(o.estado)}</td>
            <td><a class="link" href="${receiptHref}" target="_blank" rel="noopener">Ver JSON</a></td>
          </tr>`;
      }).join("");
    } catch (_) {}
  }

  function renderEvents() {
    const grid = $("eventsGrid");
    if (!events.length) {
      grid.innerHTML = '<p style="color:var(--muted);">No hay eventos disponibles.</p>';
      return;
    }
    grid.innerHTML = events.map((ev) => {
      const imgUrl = ev.imagenUrl
        ? (ev.imagenUrl.startsWith("http") ? ev.imagenUrl : `${API}/events/${ev.id}/image`)
        : "";
      const isSelected = selectedEvent && selectedEvent.id === ev.id;
      return `
        <article class="event-card ${isSelected ? "selected" : ""}" data-id="${ev.id}">
          ${imgUrl ? `<img src="${imgUrl}" alt="${escapeHtml(ev.nombre)}" />` : ""}
          <div class="event-title">${escapeHtml(ev.nombre)}</div>
          <div class="event-meta">${fmtDate(ev.fechaEvento)} · ${escapeHtml(ev.ubicacion)}</div>
          <div class="event-meta">Disponibles: <strong>${ev.entradasDisponibles}</strong></div>
          <div class="event-price">${fmtCLP(ev.precio)}</div>
        </article>`;
    }).join("");

    grid.querySelectorAll(".event-card").forEach((card) => {
      card.addEventListener("click", () => {
        const id = Number(card.dataset.id);
        selectedEvent = events.find((e) => e.id === id) || null;
        renderEvents();
        updatePreview();
      });
    });
  }

  function updatePreview() {
    const qty = Math.max(1, Number($("ticketQty").value || 1));
    if (!selectedEvent) {
      $("prevName").textContent = "—";
      $("prevDate").textContent = "—";
      $("prevQty").textContent = "0";
      $("prevUnit").textContent = "$0";
      $("prevTotal").textContent = "$0";
      $("buyNowBtn").disabled = true;
      $("produceBtn").disabled = true;
      return;
    }
    $("selectedEventInfo").textContent = `Seleccionado: ${selectedEvent.nombre} (${selectedEvent.entradasDisponibles} cupos disponibles)`;
    $("prevName").textContent = selectedEvent.nombre;
    $("prevDate").textContent = fmtDate(selectedEvent.fechaEvento);
    $("prevQty").textContent = String(qty);
    $("prevUnit").textContent = fmtCLP(selectedEvent.precio);
    $("prevTotal").textContent = fmtCLP(Number(selectedEvent.precio) * qty);
    $("buyNowBtn").disabled = false;
    $("produceBtn").disabled = false;
  }

  function renderConfirmed(summary) {
    const receiptHref = summary.comprobanteUrl && summary.comprobanteUrl.startsWith("http")
      ? summary.comprobanteUrl
      : `${API}/orders/${summary.orderId}/receipt`;

    $("confirmedSummary").innerHTML = `
      <div class="summary-row"><span>N° Orden</span><strong>#${summary.orderId}</strong></div>
      <div class="summary-row"><span>Message ID (Cola)</span><strong style="font-size:0.75rem;">${escapeHtml(summary.messageId)}</strong></div>
      <div class="summary-row"><span>Evento</span><strong>${escapeHtml(summary.nombreEvento)}</strong></div>
      <div class="summary-row"><span>Fecha</span><strong>${fmtDate(summary.fechaEvento)}</strong></div>
      <div class="summary-row"><span>Comprador</span><strong>${escapeHtml(summary.compradorEmail)}</strong></div>
      <div class="summary-row"><span>Entradas</span><strong>${summary.cantidad}</strong></div>
      <div class="summary-row"><span>Precio unitario</span><strong>${fmtCLP(summary.precioUnitario)}</strong></div>
      <div class="summary-row total"><span>Total pagado</span><span>${fmtCLP(summary.total)}</span></div>
      <div style="margin-top:8px;">
        <a class="link" href="${receiptHref}" target="_blank" rel="noopener">Descargar comprobante JSON (Cloud Storage)</a>
      </div>`;
  }

  async function callPurchase(endpoint) {
    const payload = {
      eventoId: selectedEvent.id,
      cantidad: Math.max(1, Number($("ticketQty").value || 1)),
      compradorEmail: $("buyerEmail").value || "cliente@duocuc.cl"
    };
    const res = await fetch(`${API}${endpoint}`, {
      method: "POST",
      headers: authHeaders({ "Content-Type": "application/json" }),
      body: JSON.stringify(payload)
    });
    const text = await res.text();
    if (!res.ok) throw new Error(text || `HTTP ${res.status}`);
    return JSON.parse(text);
  }

  function escapeHtml(s) {
    return String(s || "").replace(/[&<>"']/g, (c) => ({
      "&": "&amp;", "<": "&lt;", ">": "&gt;", '"': "&quot;", "'": "&#39;"
    }[c]));
  }

  $("ticketQty").addEventListener("input", updatePreview);
  $("refreshBtn").addEventListener("click", () => {
    loadEvents();
    loadQueueStatus();
    loadOrders();
  });

  $("produceBtn").addEventListener("click", async () => {
    if (!selectedEvent) return;
    try {
      const data = await callPurchase("/tickets/produce");
      showMsg(`Mensaje encolado en RabbitMQ (${data.queue}) · messageId=${data.messageId}`);
      await loadQueueStatus();
    } catch (e) {
      showMsg(`Error al encolar: ${e.message}`, true);
    }
  });

  $("consumeBtn").addEventListener("click", async () => {
    try {
      const res = await fetch(`${API}/tickets/consume`, {
        method: "POST",
        headers: authHeaders()
      });
      const data = await res.json();
      if (data.status === "EMPTY") {
        showMsg("La cola RabbitMQ no tiene mensajes pendientes por consumir.");
        return;
      }
      renderConfirmed(data);
      showMsg(`Mensaje consumido y Orden #${data.orderId} confirmada por ${fmtCLP(data.total)}.`);
      await Promise.all([loadEvents(), loadQueueStatus(), loadOrders()]);
      if (selectedEvent) {
        selectedEvent = events.find((e) => e.id === selectedEvent.id) || null;
        updatePreview();
      }
    } catch (e) {
      showMsg(`Error al consumir de la cola: ${e.message}`, true);
    }
  });

  $("buyNowBtn").addEventListener("click", async () => {
    if (!selectedEvent) return;
    try {
      const data = await callPurchase("/tickets/purchase");
      renderConfirmed(data);
      showMsg(`Compra completada via RabbitMQ · Orden #${data.orderId} (${fmtCLP(data.total)}).`);
      await Promise.all([loadEvents(), loadQueueStatus(), loadOrders()]);
      if (selectedEvent) {
        selectedEvent = events.find((e) => e.id === selectedEvent.id) || null;
        updatePreview();
      }
    } catch (e) {
      showMsg(`Error en compra: ${e.message}`, true);
    }
  });

  $("createEventForm").addEventListener("submit", async (e) => {
    e.preventDefault();
    const rawDate = $("evFecha").value;
    const payload = {
      nombre: $("evNombre").value.trim(),
      descripcion: $("evDesc").value.trim(),
      fechaEvento: rawDate.length === 16 ? `${rawDate}:00` : rawDate,
      ubicacion: $("evUbicacion").value.trim(),
      precio: Number($("evPrecio").value),
      entradasDisponibles: Number($("evStock").value)
    };
    try {
      const res = await fetch(`${API}/events`, {
        method: "POST",
        headers: authHeaders({ "Content-Type": "application/json" }),
        body: JSON.stringify(payload)
      });
      if (!res.ok) throw new Error(await res.text());
      const created = await res.json();

      const fileInput = $("evImagen");
      if (fileInput.files && fileInput.files[0]) {
        const fd = new FormData();
        fd.append("file", fileInput.files[0]);
        await fetch(`${API}/events/${created.id}/image`, {
          method: "POST",
          headers: authHeaders(),
          body: fd
        });
      }

      $("createEventForm").reset();
      showMsg(`Evento "${created.nombre}" agregado correctamente.`);
      await loadEvents();
    } catch (err) {
      showMsg(`No se pudo crear el evento: ${err.message}`, true);
    }
  });

  (async function bootstrap() {
    await initAzureAuth();
    await Promise.all([loadEvents(), loadQueueStatus(), loadOrders()]);
  })();
})();
