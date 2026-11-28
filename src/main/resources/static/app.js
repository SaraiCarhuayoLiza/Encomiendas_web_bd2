(() => {
    const API = {
        authRegistro: "/api/auth/registro",
        authLogin: "/api/auth/login",
        authMe: "/api/auth/me",
        authLogout: "/api/auth/logout",
        clientes: "/api/clientes",
        encomiendas: "/api/encomiendas",
        adminEncomiendasNodo: (agencia) => `/api/admin/encomiendas/nodo/${encodeURIComponent(agencia)}`,
        adminEncomiendasReconstruida: "/api/admin/encomiendas/reconstruida",
        misEnvios: "/api/encomiendas/mis-envios",
        rastreo: (id) => `/api/encomiendas/rastreo/${encodeURIComponent(id)}`
    };

    const state = {
        session: { autenticado: false, rol: null, clienteId: null, nombre: null, ciudad: null, email: null },
        activeView: "vista-inicio",
        activeAdminTab: "admin-tab-encomiendas",
        activeNodoAdmin: "reconstruida",
        clientesAdmin: [],
        encomiendasAdmin: [],
        encomiendasConsolidado: []
    };

    // =========================================================================
    // Utilidades de red y UI
    // =========================================================================
    async function apiFetch(url, options = {}) {
        const config = {
            credentials: "same-origin",
            headers: { "Content-Type": "application/json", ...(options.headers || {}) },
            ...options
        };

        const response = await fetch(url, config);
        const contentType = response.headers.get("content-type") || "";
        const data = contentType.includes("application/json")
            ? await response.json()
            : null;

        if (!response.ok) {
            let detailText = "";
            if (data && data.details && typeof data.details === "object") {
                detailText = " (" + Object.values(data.details).join("; ") + ")";
            }
            const msg = (data && data.message ? data.message : `Error HTTP ${response.status}`) + detailText;
            throw new Error(msg);
        }
        return data;
    }

    function escapeHtml(value) {
        if (value === null || value === undefined) return "";
        return String(value)
            .replace(/&/g, "&amp;")
            .replace(/</g, "&lt;")
            .replace(/>/g, "&gt;")
            .replace(/"/g, "&quot;")
            .replace(/'/g, "&#39;");
    }

    function formatDate(isoString) {
        if (!isoString) return "-";
        const date = new Date(isoString);
        if (Number.isNaN(date.getTime())) return isoString;
        return date.toLocaleString("es-PE", {
            year: "numeric",
            month: "2-digit",
            day: "2-digit",
            hour: "2-digit",
            minute: "2-digit"
        });
    }

    function formatCurrency(amount) {
        const num = Number(amount);
        return Number.isNaN(num) ? "0.00" : num.toFixed(2);
    }

    function getEstadoBadgeClass(estado) {
        if (estado === "Entregado") return "status-entregado";
        if (estado === "En destino") return "status-destino";
        if (estado === "En tránsito") return "status-transito";
        return "status-origen";
    }

    function showToast(message, type = "success") {
        const container = document.getElementById("toast-container");
        const toast = document.createElement("div");
        toast.className = `toast toast-${type}`;
        toast.textContent = message;
        container.appendChild(toast);
        setTimeout(() => toast.remove(), 4200);
    }

    // =========================================================================
    // Menú móvil y Modales de Registro e Inicio de Sesión
    // =========================================================================
    function toggleMobileMenu(forceState) {
        const drawer = document.getElementById("header-drawer");
        const toggleBtn = document.getElementById("btn-mobile-menu");
        if (!drawer || !toggleBtn) return;

        const shouldOpen = typeof forceState === "boolean"
            ? forceState
            : !drawer.classList.contains("open");

        drawer.classList.toggle("open", shouldOpen);
        toggleBtn.classList.toggle("open", shouldOpen);
        toggleBtn.setAttribute("aria-expanded", String(shouldOpen));
    }

    function openModal(modalId) {
        toggleMobileMenu(false);
        closeAllModals();
        const modal = document.getElementById(modalId);
        if (modal) modal.classList.remove("hidden");
    }

    function closeAllModals() {
        document.querySelectorAll(".modal-backdrop").forEach((m) => m.classList.add("hidden"));
    }

    // =========================================================================
    // Gestión de Sesión y Visibilidad por Rol
    // =========================================================================
    function isAdmin() {
        return state.session.autenticado && state.session.rol === "ADMIN";
    }

    function isCliente() {
        return state.session.autenticado && state.session.rol === "CLIENTE";
    }

    function applyRoleUI() {
        const guestActions = document.getElementById("auth-guest-actions");
        const userActions = document.getElementById("auth-user-actions");
        const tabCliente = document.getElementById("tab-cliente");
        const tabAdmin = document.getElementById("tab-admin");

        const heroGuest = document.getElementById("hero-actions-guest");
        const heroCliente = document.getElementById("hero-actions-cliente");
        const heroAdmin = document.getElementById("hero-actions-admin");

        if (state.session.autenticado) {
            guestActions.classList.add("hidden");
            userActions.classList.remove("hidden");

            document.getElementById("user-chip-name").textContent = state.session.nombre || state.session.email;
            const roleEl = document.getElementById("user-chip-role");
            const dotEl = document.getElementById("user-role-dot");
            roleEl.textContent = isAdmin() ? "Admin" : "Cliente";
            roleEl.classList.toggle("is-admin", isAdmin());
            dotEl.classList.toggle("is-admin", isAdmin());
        } else {
            guestActions.classList.remove("hidden");
            userActions.classList.add("hidden");
        }

        tabCliente.classList.toggle("hidden", !isCliente());
        tabAdmin.classList.toggle("hidden", !isAdmin());

        heroGuest.classList.toggle("hidden", state.session.autenticado);
        heroCliente.classList.toggle("hidden", !isCliente());
        heroAdmin.classList.toggle("hidden", !isAdmin());

        if (isCliente()) {
            document.getElementById("cliente-welcome-nombre").textContent = state.session.nombre || "Cliente";
            document.getElementById("cliente-welcome-meta").textContent =
                `Ciudad: ${state.session.ciudad || "-"} · Correo: ${state.session.email || "-"}`;
            document.getElementById("enc-remitente-actual").textContent =
                `${state.session.nombre} (${state.session.ciudad || "Cliente"})`;
        }
    }

    function navigateTo(targetView) {
        toggleMobileMenu(false);
        if (targetView === "vista-cliente" && !isCliente()) {
            openModal("modal-login");
            return;
        }
        if (targetView === "vista-admin" && !isAdmin()) {
            showToast("Solo el Administrador puede acceder a esta sección.", "error");
            openModal("modal-login");
            return;
        }

        state.activeView = targetView;

        document.querySelectorAll(".nav-tab").forEach((tab) => {
            tab.classList.toggle("active", tab.dataset.view === targetView);
        });
        document.querySelectorAll(".view-section").forEach((section) => {
            section.classList.toggle("active", section.id === targetView);
        });

        loadActiveView();
    }

    function loadActiveView() {
        if (state.activeView === "vista-cliente" && isCliente()) {
            cargarMisEnvios();
        } else if (state.activeView === "vista-admin" && isAdmin()) {
            cargarAdminClientes();
            cargarAdminEncomiendas();
        }
    }

    async function cargarSesionActual() {
        try {
            const sesion = await apiFetch(API.authMe);
            state.session = sesion || { autenticado: false };
        } catch (_err) {
            state.session = { autenticado: false };
        }
        applyRoleUI();
    }

    async function handleRegistroCliente(event) {
        event.preventDefault();
        const form = event.currentTarget;
        const payload = {
            nombre: form.nombre.value.trim(),
            ciudad: form.ciudad.value.trim(),
            dni: form.dni.value.trim(),
            telefono: form.telefono.value.trim(),
            email: form.email.value.trim(),
            password: form.password.value
        };

        if (!/^[0-9]{9}$/.test(payload.telefono)) {
            showToast("El número de celular debe tener exactamente 9 dígitos numéricos.", "error");
            return;
        }

        try {
            const sesion = await apiFetch(API.authRegistro, {
                method: "POST",
                body: JSON.stringify(payload)
            });
            state.session = sesion;
            form.reset();
            closeAllModals();
            applyRoleUI();
            showToast(`¡Bienvenido, ${sesion.nombre}! Tu cuenta fue creada correctamente.`);
            navigateTo(isAdmin() ? "vista-admin" : "vista-cliente");
        } catch (err) {
            showToast(err.message, "error");
        }
    }

    async function handleLogin(event) {
        event.preventDefault();
        const form = event.currentTarget;
        const payload = {
            email: form.email.value.trim(),
            password: form.password.value
        };

        try {
            const sesion = await apiFetch(API.authLogin, {
                method: "POST",
                body: JSON.stringify(payload)
            });
            state.session = sesion;
            form.reset();
            closeAllModals();
            applyRoleUI();

            if (isAdmin()) {
                showToast("Sesión iniciada como Administrador.");
                navigateTo("vista-admin");
            } else {
                showToast(`¡Hola de nuevo, ${sesion.nombre}!`);
                navigateTo("vista-cliente");
            }
        } catch (err) {
            showToast(err.message, "error");
        }
    }

    async function handleLogout() {
        try {
            await apiFetch(API.authLogout, { method: "POST" });
        } catch (_err) {
            // Limpiar estado local incluso si la sesión ya expiró
        }
        state.session = { autenticado: false, rol: null, clienteId: null, nombre: null, ciudad: null, email: null };
        applyRoleUI();
        navigateTo("vista-inicio");
        showToast("Sesión cerrada correctamente.");
    }

    // =========================================================================
    // PÁGINA RASTREA: Buscador público con línea ilustrada de 4 etapas
    // =========================================================================
    function updateTrackingJourney(estado) {
        const journey = document.getElementById("tracking-journey");
        if (!journey) return;

        const steps = ["En origen", "En tránsito", "En destino", "Entregado"];
        const stepEls = journey.querySelectorAll(".journey-step");

        if (!estado) {
            journey.setAttribute("data-stage", "preview");
            stepEls.forEach((el) => el.classList.remove("is-done", "is-current", "is-pending"));
            return;
        }

        const currentIdx = Math.max(0, steps.indexOf(estado));
        journey.setAttribute("data-stage", String(currentIdx));
        stepEls.forEach((el, idx) => {
            el.classList.toggle("is-done", idx < currentIdx);
            el.classList.toggle("is-current", idx === currentIdx);
            el.classList.toggle("is-pending", idx > currentIdx);
        });
    }

    async function handleRastreo(event) {
        event.preventDefault();
        const idInput = document.getElementById("rastreo-id");
        const box = document.getElementById("rastreo-resultado");
        const codigo = idInput.value.trim();
        if (!codigo) return;

        try {
            const res = await apiFetch(API.rastreo(codigo));
            updateTrackingJourney(res.estado);
            box.classList.remove("hidden");
            box.innerHTML = `
                <dl>
                    <dt>Código seguimiento:</dt>
                    <dd><strong>${escapeHtml(res.codigoSeguimiento || "#" + res.id)}</strong> <small>(Orden #${escapeHtml(res.id)})</small></dd>
                    <dt>Estado actual:</dt>
                    <dd><span class="badge ${getEstadoBadgeClass(res.estado)}">${escapeHtml(res.estado)}</span></dd>
                    <dt>Agencia origen:</dt>
                    <dd>${escapeHtml(res.agenciaOrigen)}</dd>
                    <dt>Ciudad destino:</dt>
                    <dd>${escapeHtml(res.ciudadDestino)}</dd>
                    <dt>Descripción:</dt>
                    <dd>${escapeHtml(res.descripcionPaquete)}</dd>
                    <dt>Fecha registro:</dt>
                    <dd>${escapeHtml(formatDate(res.fecha))}</dd>
                </dl>`;
        } catch (err) {
            updateTrackingJourney(null);
            box.classList.remove("hidden");
            box.innerHTML = `<p>${escapeHtml(err.message)}</p>`;
            showToast(err.message, "error");
        }
    }

    // =========================================================================
    // PÁGINA TARIFARIO (Simulador) Y PÁGINA CONTACTO
    // =========================================================================
    // Clave canonica ordenada alfabeticamente (ciudadA-ciudadB) para las 6 agencias
    const TARIFAS = {
        "Ica-Lima": { sobre: 15, pequeno: 24, mediano: 38, grande: 55, tiempo: "12 a 24 horas" },
        "Arequipa-Ica": { sobre: 18, pequeno: 30, mediano: 46, grande: 68, tiempo: "24 horas" },
        "Cusco-Ica": { sobre: 20, pequeno: 34, mediano: 50, grande: 74, tiempo: "24 a 36 horas" },
        "Ica-Trujillo": { sobre: 20, pequeno: 34, mediano: 52, grande: 76, tiempo: "24 a 36 horas" },
        "Ica-Piura": { sobre: 22, pequeno: 38, mediano: 58, grande: 86, tiempo: "36 a 48 horas" },
        "Arequipa-Lima": { sobre: 20, pequeno: 35, mediano: 52, grande: 78, tiempo: "24 a 36 horas" },
        "Cusco-Lima": { sobre: 22, pequeno: 36, mediano: 54, grande: 80, tiempo: "24 a 36 horas" },
        "Lima-Trujillo": { sobre: 18, pequeno: 28, mediano: 44, grande: 64, tiempo: "12 a 24 horas" },
        "Lima-Piura": { sobre: 20, pequeno: 34, mediano: 52, grande: 76, tiempo: "24 a 36 horas" },
        "Arequipa-Cusco": { sobre: 16, pequeno: 26, mediano: 40, grande: 58, tiempo: "12 a 24 horas" },
        "Arequipa-Trujillo": { sobre: 24, pequeno: 42, mediano: 64, grande: 94, tiempo: "36 a 48 horas" },
        "Arequipa-Piura": { sobre: 26, pequeno: 46, mediano: 70, grande: 102, tiempo: "48 horas" },
        "Cusco-Trujillo": { sobre: 24, pequeno: 44, mediano: 66, grande: 96, tiempo: "36 a 48 horas" },
        "Cusco-Piura": { sobre: 26, pequeno: 48, mediano: 72, grande: 105, tiempo: "48 horas" },
        "Piura-Trujillo": { sobre: 16, pequeno: 26, mediano: 40, grande: 60, tiempo: "12 a 24 horas" }
    };

    function routeKey(a, b) {
        return a <= b ? `${a}-${b}` : `${b}-${a}`;
    }

    const TIPOS_ORDEN = ["sobre", "pequeno", "mediano", "grande"];
    let simTipoActual = "pequeno";

    const CATEGORIAS_INFO = {
        sobre: {
            titulo: "Sobre",
            pesoMax: "1 kg",
            esFijo: true,
            descripcion: "Documentos simples, cartas o contratos en sobre manila / Tamaño A4.",
            specs: "Peso máximo: 1 kg  |  Precio fijo por ruta",
            img: "images/sobre.jpg",
            alt: "Ilustración referencial de sobre de documentos RutaSur"
        },
        pequeno: {
            titulo: "Paquete Pequeño",
            pesoMax: "5 kg",
            esFijo: false,
            descripcion: "Artículos personales, accesorios o cajas compactas (hasta 30 × 25 × 20 cm).",
            specs: "Peso máximo: 5 kg  |  Precio estimado sujeto a pesaje en agencia",
            img: "images/paquete-pequeno.jpg",
            alt: "Ilustración referencial de paquete pequeño RutaSur"
        },
        mediano: {
            titulo: "Paquete Mediano",
            pesoMax: "15 kg",
            esFijo: false,
            descripcion: "Ropa, calzado, equipos embalados o cajas medianas (hasta 45 × 35 × 30 cm).",
            specs: "Peso máximo: 15 kg  |  Precio estimado sujeto a pesaje en agencia",
            img: "images/paquete-mediano.jpg",
            alt: "Ilustración referencial de paquete mediano RutaSur"
        },
        grande: {
            titulo: "Paquete Grande",
            pesoMax: "30 kg",
            esFijo: false,
            descripcion: "Cajas voluminosas, mercadería comercial o repuestos pesados (hasta 65 × 50 × 45 cm).",
            specs: "Peso máximo: 30 kg  |  Precio estimado sujeto a pesaje y volumen en agencia",
            img: "images/paquete-grande.jpg",
            alt: "Ilustración referencial de paquete grande RutaSur"
        }
    };

    function calcularTarifaLocal(origen, destino, tipo) {
        if (origen === destino) {
            return { precio: 12, tiempo: "Entrega el mismo día (envío local)" };
        }
        const ruta = TARIFAS[routeKey(origen, destino)] || TARIFAS["Ica-Lima"];
        return { precio: ruta[tipo] ?? 24, tiempo: `Tiempo referencial de llegada: ${ruta.tiempo}.` };
    }

    function seleccionarTipoSimulador(tipo) {
        if (!CATEGORIAS_INFO[tipo]) return;
        simTipoActual = tipo;
        actualizarSimuladorTarifa();
    }

    function actualizarSimuladorTarifa() {
        const origen = document.getElementById("sim-origen").value;
        const destino = document.getElementById("sim-destino").value;
        const tipo = simTipoActual;
        const info = CATEGORIAS_INFO[tipo] || CATEGORIAS_INFO.pequeno;
        const { precio, tiempo } = calcularTarifaLocal(origen, destino, tipo);

        document.querySelectorAll("#sim-pills .sim-pill").forEach((btn) => {
            btn.classList.toggle("active", btn.dataset.tipo === tipo);
        });

        document.getElementById("sim-artwork").innerHTML =
            `<img src="${escapeHtml(info.img)}" alt="${escapeHtml(info.alt)}" loading="eager">`;
        document.getElementById("sim-cat-titulo").textContent = info.titulo;
        document.getElementById("sim-cat-descripcion").textContent = info.descripcion;
        document.getElementById("sim-specs-line").textContent = info.specs;

        const tipoPrecioBadge = document.getElementById("sim-cat-tipo-precio");
        tipoPrecioBadge.textContent = info.esFijo ? "Precio fijo" : "Precio estimado";
        tipoPrecioBadge.className = `badge ${info.esFijo ? "badge-teal" : "badge-orange"}`;

        document.getElementById("sim-precio-etiqueta").textContent = info.esFijo
            ? "Precio fijo"
            : "Precio estimado";
        document.getElementById("sim-precio").textContent = `S/ ${precio.toFixed(2)}`;
        document.getElementById("sim-detalle").textContent = origen === destino
            ? `Envío local en ${origen} · Entrega el mismo día.`
            : tiempo;

        return { origen, destino, tipo, precio };
    }

    function actualizarTarifaFormularioEnvio() {
        const origen = document.getElementById("enc-agencia").value;
        const destino = document.getElementById("enc-destino").value;
        const tipo = document.getElementById("enc-tipo").value;
        const { precio, tiempo } = calcularTarifaLocal(origen, destino, tipo);

        document.getElementById("enc-tarifa-precio").textContent = `S/ ${precio.toFixed(2)}`;
        document.getElementById("enc-tarifa-detalle").textContent =
            `Ruta ${origen} → ${destino} · ${tiempo} (tarifa oficial)`;
    }

    function handleUsarCotizacion() {
        const { origen, destino, tipo, precio } = actualizarSimuladorTarifa();
        document.getElementById("enc-agencia").value = origen;
        document.getElementById("enc-destino").value = destino;
        document.getElementById("enc-tipo").value = tipo;
        actualizarTarifaFormularioEnvio();

        if (isCliente()) {
            navigateTo("vista-cliente");
            showToast(`Tarifa aplicada (${origen} → ${destino}: S/ ${precio.toFixed(2)}). Completa los datos del destinatario.`);
        } else {
            showToast("Inicia sesión o crea tu cuenta de cliente para registrar tu encomienda.");
            openModal("modal-registro");
        }
    }

    function handleContacto(event) {
        event.preventDefault();
        const form = event.currentTarget;
        const nombre = document.getElementById("cnt-nombre").value.trim();
        const agencia = document.getElementById("cnt-agencia").value;
        showToast(`¡Gracias, ${nombre}! Tu consulta para ${agencia} fue registrada. Te responderemos pronto.`);
        form.reset();
    }

    // =========================================================================
    // VISTA 2: CLIENTE AUTENTICADO (Nuevo envío + Mis Encomiendas)
    // =========================================================================
    async function handleCrearEncomienda(event) {
        event.preventDefault();
        const form = event.currentTarget;
        const payload = {
            destinatarioNombre: form.destinatarioNombre.value.trim(),
            destinatarioDni: form.destinatarioDni.value.trim(),
            descripcionPaquete: form.descripcionPaquete.value.trim(),
            ciudadDestino: form.ciudadDestino.value,
            agenciaOrigen: form.agenciaOrigen.value,
            tipoPaquete: form.tipoPaquete.value
        };

        try {
            const creada = await apiFetch(API.encomiendas, {
                method: "POST",
                body: JSON.stringify(payload)
            });
            showToast(
                `Encomienda ${creada.codigoSeguimiento || "#" + creada.id} registrada en ${creada.agenciaOrigen} · Costo: S/ ${formatCurrency(creada.costoEnvio)}.`
            );
            form.reset();
            actualizarTarifaFormularioEnvio();
            await cargarMisEnvios();
        } catch (err) {
            showToast(err.message, "error");
        }
    }

    async function cargarMisEnvios() {
        const tbody = document.getElementById("tabla-mis-envios");
        try {
            const envios = await apiFetch(API.misEnvios);
            if (!envios.length) {
                tbody.innerHTML = '<tr><td colspan="6" class="empty-cell">Aún no tienes encomiendas registradas.</td></tr>';
                return;
            }
            tbody.innerHTML = envios
                .map(
                    (e) => `
                    <tr>
                        <td><strong>${escapeHtml(e.codigoSeguimiento || "#" + e.id)}</strong></td>
                        <td>${escapeHtml(e.destinatarioNombre)}<br><small>DNI: ${escapeHtml(e.destinatarioDni)}</small></td>
                        <td>${escapeHtml(e.descripcionPaquete)}</td>
                        <td>${escapeHtml(e.agenciaOrigen)} → ${escapeHtml(e.ciudadDestino)}</td>
                        <td>S/ ${escapeHtml(formatCurrency(e.costoEnvio))}</td>
                        <td><span class="badge ${getEstadoBadgeClass(e.estado)}">${escapeHtml(e.estado)}</span></td>
                    </tr>`
                )
                .join("");
        } catch (err) {
            tbody.innerHTML = `<tr><td colspan="6" class="empty-cell">Error: ${escapeHtml(err.message)}</td></tr>`;
            showToast(err.message, "error");
        }
    }

    // =========================================================================
    // VISTA 3: ADMINISTRADOR (Sub-tabs, KPIs, Buscadores y Dashboard)
    // =========================================================================
    function switchAdminTab(tabId) {
        state.activeAdminTab = tabId;
        document.querySelectorAll("#admin-subnav .admin-subtab").forEach((btn) => {
            const active = btn.dataset.adminTab === tabId;
            btn.classList.toggle("active", active);
            btn.setAttribute("aria-selected", String(active));
        });
        document.querySelectorAll("#vista-admin .admin-panel-view").forEach((panel) => {
            panel.classList.toggle("active", panel.id === tabId);
        });
        if (tabId === "admin-tab-dashboard") {
            cargarDashboardAdmin();
        }
    }

    function actualizarKpisClientes(clientes) {
        const total = clientes.length;
        const admins = clientes.filter((c) => c.rol === "ADMIN").length;
        const soloClientes = total - admins;
        const ciudades = new Set(clientes.map((c) => (c.ciudad || "").trim()).filter(Boolean)).size;

        document.getElementById("subtab-count-clientes").textContent = total;
        document.getElementById("kpi-cli-total").textContent = total;
        document.getElementById("kpi-cli-clientes").textContent = soloClientes;
        document.getElementById("kpi-cli-admins").textContent = admins;
        document.getElementById("kpi-cli-ciudades").textContent = ciudades;
    }

    function renderTablaAdminClientes() {
        const tbody = document.getElementById("tabla-admin-clientes");
        const query = (document.getElementById("buscar-admin-clientes").value || "").trim().toLowerCase();

        const filtrados = !query
            ? state.clientesAdmin
            : state.clientesAdmin.filter((c) =>
                  [c.nombre, c.ciudad, c.dni, c.telefono, c.email, c.rol]
                      .some((v) => String(v || "").toLowerCase().includes(query))
              );

        if (!filtrados.length) {
            tbody.innerHTML = '<tr><td colspan="8" class="empty-cell">No se encontraron clientes con ese criterio.</td></tr>';
            return;
        }

        tbody.innerHTML = filtrados
            .map(
                (c) => `
                <tr>
                    <td>${escapeHtml(c.id)}</td>
                    <td><strong>${escapeHtml(c.nombre)}</strong></td>
                    <td>${escapeHtml(c.ciudad)}</td>
                    <td>${escapeHtml(c.dni)}</td>
                    <td>${escapeHtml(c.telefono)}</td>
                    <td>${escapeHtml(c.email)}</td>
                    <td><span class="badge ${c.rol === "ADMIN" ? "badge-orange" : "badge-teal"}">${escapeHtml(c.rol || "CLIENTE")}</span></td>
                    <td class="actions-cell">
                        <button type="button" class="btn btn-outline btn-sm btn-edit-cli" data-id="${escapeHtml(c.id)}">Editar</button>
                        <button type="button" class="btn btn-danger btn-sm btn-del-cli" data-id="${escapeHtml(c.id)}">Eliminar</button>
                    </td>
                </tr>`
            )
            .join("");
    }

    async function cargarAdminClientes() {
        const tbody = document.getElementById("tabla-admin-clientes");
        try {
            const clientes = await apiFetch(API.clientes);
            state.clientesAdmin = clientes;
            actualizarKpisClientes(clientes);
            renderTablaAdminClientes();
            if (state.activeAdminTab === "admin-tab-dashboard") {
                renderDashboardAdmin();
            }
        } catch (err) {
            tbody.innerHTML = `<tr><td colspan="8" class="empty-cell">Error: ${escapeHtml(err.message)}</td></tr>`;
            showToast(err.message, "error");
        }
    }

    function abrirFormularioEditarCliente(id) {
        const cliente = state.clientesAdmin.find((c) => Number(c.id) === Number(id));
        if (!cliente) return;

        document.getElementById("edit-cli-id").value = cliente.id;
        document.getElementById("edit-cli-id-label").textContent = cliente.id;
        document.getElementById("edit-cli-nombre").value = cliente.nombre;
        document.getElementById("edit-cli-ciudad").value = cliente.ciudad;
        document.getElementById("edit-cli-dni").value = cliente.dni;
        document.getElementById("edit-cli-telefono").value = cliente.telefono;
        document.getElementById("edit-cli-email").value = cliente.email;
        document.getElementById("edit-cli-rol").value = cliente.rol || "CLIENTE";

        document.getElementById("form-editar-cliente").classList.remove("hidden");
    }

    function cerrarFormularioEditarCliente() {
        const form = document.getElementById("form-editar-cliente");
        form.reset();
        form.classList.add("hidden");
    }

    async function handleEditarCliente(event) {
        event.preventDefault();
        const id = document.getElementById("edit-cli-id").value;
        const payload = {
            nombre: document.getElementById("edit-cli-nombre").value.trim(),
            ciudad: document.getElementById("edit-cli-ciudad").value.trim(),
            dni: document.getElementById("edit-cli-dni").value.trim(),
            telefono: document.getElementById("edit-cli-telefono").value.trim(),
            email: document.getElementById("edit-cli-email").value.trim(),
            rol: document.getElementById("edit-cli-rol").value
        };

        try {
            await apiFetch(`${API.clientes}/${encodeURIComponent(id)}`, {
                method: "PUT",
                body: JSON.stringify(payload)
            });
            showToast(`Cliente #${id} actualizado en clientes_publico y clientes_sensible.`);
            cerrarFormularioEditarCliente();
            await cargarAdminClientes();
        } catch (err) {
            showToast(err.message, "error");
        }
    }

    async function handleEliminarCliente(id) {
        const confirmed = window.confirm(
            `¿Eliminar cliente #${id}? Se eliminará de clientes_publico y por ON DELETE CASCADE también de clientes_sensible.`
        );
        if (!confirmed) return;

        try {
            const res = await apiFetch(`${API.clientes}/${encodeURIComponent(id)}`, {
                method: "DELETE"
            });
            showToast(res && res.mensaje ? res.mensaje : `Cliente #${id} eliminado.`);
            await cargarAdminClientes();
        } catch (err) {
            showToast(err.message, "error");
        }
    }

    function actualizarKpisEncomiendas(encomiendas) {
        const total = encomiendas.length;
        const transito = encomiendas.filter((e) => e.estado === "En tránsito").length;
        const pendientes = encomiendas.filter((e) => e.estado === "En origen" || e.estado === "En destino").length;
        const ingresos = encomiendas.reduce((sum, e) => sum + (Number(e.costoEnvio) || 0), 0);

        document.getElementById("kpi-enc-total").textContent = total;
        document.getElementById("kpi-enc-transito").textContent = transito;
        document.getElementById("kpi-enc-pendientes").textContent = pendientes;
        document.getElementById("kpi-enc-ingresos").textContent = `S/ ${ingresos.toFixed(2)}`;
        if (state.activeNodoAdmin === "reconstruida") {
            document.getElementById("subtab-count-encomiendas").textContent = total;
        }
    }

    function renderTablaAdminEncomiendas() {
        const tbody = document.getElementById("tabla-admin-encomiendas");
        const countEl = document.getElementById("admin-enc-count-label");
        const query = (document.getElementById("buscar-admin-encomiendas").value || "").trim().toLowerCase();

        const filtradas = !query
            ? state.encomiendasAdmin
            : state.encomiendasAdmin.filter((e) =>
                  [
                      e.codigoSeguimiento,
                      e.id,
                      e.remitenteNombre,
                      e.destinatarioNombre,
                      e.destinatarioDni,
                      e.descripcionPaquete,
                      e.agenciaOrigen,
                      e.ciudadDestino,
                      e.estado
                  ].some((v) => String(v || "").toLowerCase().includes(query))
              );

        countEl.textContent = `${filtradas.length} de ${state.encomiendasAdmin.length} encomiendas mostradas`;

        if (!filtradas.length) {
            tbody.innerHTML = '<tr><td colspan="10" class="empty-cell">No se encontraron encomiendas con ese criterio.</td></tr>';
            return;
        }

        tbody.innerHTML = filtradas
            .map((e) => {
                const estadoOptions = ["En origen", "En tránsito", "En destino", "Entregado"]
                    .map(
                        (opt) =>
                            `<option value="${opt}" ${e.estado === opt ? "selected" : ""}>${opt}</option>`
                    )
                    .join("");

                return `
                    <tr data-id="${escapeHtml(e.id)}" data-agencia="${escapeHtml(e.agenciaOrigen)}">
                        <td><strong>${escapeHtml(e.codigoSeguimiento || "#" + e.id)}</strong><br><small>#${escapeHtml(e.id)}</small></td>
                        <td>${escapeHtml(e.remitenteNombre || "ID " + e.remitenteId)}</td>
                        <td>${escapeHtml(e.destinatarioNombre)}<br><small>DNI: ${escapeHtml(e.destinatarioDni)}</small></td>
                        <td>${escapeHtml(e.descripcionPaquete)}</td>
                        <td><span class="badge">${escapeHtml(e.agenciaOrigen)}</span></td>
                        <td>${escapeHtml(e.ciudadDestino)}</td>
                        <td>
                            <input type="number" class="inline-input input-enc-costo" step="0.01" min="0" value="${escapeHtml(formatCurrency(e.costoEnvio))}">
                        </td>
                        <td>
                            <select class="inline-select select-enc-estado">${estadoOptions}</select>
                        </td>
                        <td>${escapeHtml(formatDate(e.fecha))}</td>
                        <td class="actions-cell">
                            <button type="button" class="btn btn-primary btn-sm btn-save-enc">Guardar</button>
                            <button type="button" class="btn btn-danger btn-sm btn-del-enc">Eliminar</button>
                        </td>
                    </tr>`;
            })
            .join("");
    }

    async function cargarAdminEncomiendas(filtro = state.activeNodoAdmin) {
        state.activeNodoAdmin = filtro || "reconstruida";
        document.querySelectorAll("#admin-encomiendas-filters .filter-chip").forEach((btn) => {
            btn.classList.toggle("active", btn.dataset.adminNodo === state.activeNodoAdmin);
        });

        const tbody = document.getElementById("tabla-admin-encomiendas");
        const badgeEl = document.getElementById("admin-enc-origen-badge");
        const esReconstruida = state.activeNodoAdmin === "reconstruida";
        const endpoint = esReconstruida
            ? API.adminEncomiendasReconstruida
            : API.adminEncomiendasNodo(state.activeNodoAdmin);
        const tablaSql = esReconstruida
            ? "encomiendas_reconstruida (UNION ALL)"
            : `encomiendas_${state.activeNodoAdmin.toLowerCase()}`;

        badgeEl.textContent = tablaSql;

        try {
            const encomiendas = await apiFetch(endpoint);
            state.encomiendasAdmin = encomiendas;
            if (esReconstruida) {
                state.encomiendasConsolidado = encomiendas;
            }
            actualizarKpisEncomiendas(encomiendas);
            renderTablaAdminEncomiendas();
        } catch (err) {
            tbody.innerHTML = `<tr><td colspan="10" class="empty-cell">Error: ${escapeHtml(err.message)}</td></tr>`;
            showToast(err.message, "error");
        }
    }

    async function cargarDashboardAdmin() {
        try {
            const todas = await apiFetch(API.adminEncomiendasReconstruida);
            state.encomiendasConsolidado = todas;
            document.getElementById("subtab-count-encomiendas").textContent = todas.length;
            renderDashboardAdmin();
        } catch (err) {
            showToast(err.message, "error");
        }
    }

    function renderDashboardAdmin() {
        const todas = state.encomiendasConsolidado;
        const total = todas.length;
        const entregados = todas.filter((e) => e.estado === "Entregado").length;
        const ingresos = todas.reduce((sum, e) => sum + (Number(e.costoEnvio) || 0), 0);

        document.getElementById("dash-total-encomiendas").textContent = total;
        document.getElementById("dash-entregados").textContent = entregados;
        document.getElementById("dash-ingresos").textContent = `S/ ${ingresos.toFixed(2)}`;
        document.getElementById("dash-clientes").textContent = state.clientesAdmin.length;

        const agencias = ["Ica", "Lima", "Arequipa", "Cusco", "Trujillo", "Piura"];
        const maxAg = Math.max(1, ...agencias.map((ag) => todas.filter((e) => e.agenciaOrigen === ag).length));
        document.getElementById("dash-por-agencia").innerHTML = agencias
            .map((ag, idx) => {
                const items = todas.filter((e) => e.agenciaOrigen === ag);
                const suma = items.reduce((s, e) => s + (Number(e.costoEnvio) || 0), 0);
                const pct = Math.round((items.length / maxAg) * 100);
                const fillClass = idx % 3 === 1 ? "fill-teal" : idx % 3 === 2 ? "fill-navy" : "";
                return `
                    <div class="dash-bar-item">
                        <div class="dash-bar-meta">
                            <span>${ag} <small>(encomiendas_${ag.toLowerCase()})</small></span>
                            <span>${items.length} envíos · S/ ${suma.toFixed(2)}</span>
                        </div>
                        <div class="dash-bar-track">
                            <div class="dash-bar-fill ${fillClass}" style="width: ${pct}%"></div>
                        </div>
                    </div>`;
            })
            .join("");

        const estados = [
            { label: "En origen", cls: "fill-navy" },
            { label: "En tránsito", cls: "" },
            { label: "En destino", cls: "" },
            { label: "Entregado", cls: "fill-teal" }
        ];
        const maxEst = Math.max(1, ...estados.map((st) => todas.filter((e) => e.estado === st.label).length));
        document.getElementById("dash-por-estado").innerHTML = estados
            .map((st) => {
                const count = todas.filter((e) => e.estado === st.label).length;
                const pct = Math.round((count / maxEst) * 100);
                const share = total ? Math.round((count / total) * 100) : 0;
                return `
                    <div class="dash-bar-item">
                        <div class="dash-bar-meta">
                            <span>${st.label}</span>
                            <span>${count} envíos (${share}%)</span>
                        </div>
                        <div class="dash-bar-track">
                            <div class="dash-bar-fill ${st.cls}" style="width: ${pct}%"></div>
                        </div>
                    </div>`;
            })
            .join("");
    }

    async function handleActualizarEncomienda(row) {
        const id = row.dataset.id;
        const agenciaOrigen = row.dataset.agencia;
        const estado = row.querySelector(".select-enc-estado").value;
        const costoEnvio = Number(row.querySelector(".input-enc-costo").value);

        try {
            await apiFetch(`${API.encomiendas}/${encodeURIComponent(id)}`, {
                method: "PUT",
                body: JSON.stringify({ estado, costoEnvio, agenciaOrigen })
            });
            showToast(`Encomienda #${id} (${agenciaOrigen}) actualizada a '${estado}'.`);
            await cargarAdminEncomiendas();
        } catch (err) {
            showToast(err.message, "error");
        }
    }

    async function handleEliminarEncomienda(row) {
        const id = row.dataset.id;
        const agenciaOrigen = row.dataset.agencia;
        const confirmed = window.confirm(
            `¿Eliminar la encomienda #${id} de la partición '${agenciaOrigen}'?`
        );
        if (!confirmed) return;

        try {
            const url = `${API.encomiendas}/${encodeURIComponent(id)}?agenciaOrigen=${encodeURIComponent(agenciaOrigen)}`;
            const res = await apiFetch(url, { method: "DELETE" });
            showToast(res && res.mensaje ? res.mensaje : `Encomienda #${id} eliminada.`);
            await cargarAdminEncomiendas();
        } catch (err) {
            showToast(err.message, "error");
        }
    }

    // =========================================================================
    // Inicialización de eventos
    // =========================================================================
    function initEvents() {
        document.getElementById("btn-mobile-menu").addEventListener("click", () => toggleMobileMenu());

        document.querySelectorAll(".nav-tab").forEach((tab) => {
            tab.addEventListener("click", () => navigateTo(tab.dataset.view));
        });

        document.querySelectorAll("[data-go-view]").forEach((btn) => {
            btn.addEventListener("click", (e) => {
                e.preventDefault();
                navigateTo(btn.dataset.goView);
                window.scrollTo({ top: 0, behavior: "smooth" });
            });
        });

        document.getElementById("btn-footer-ingresar").addEventListener("click", () => {
            if (isAdmin()) {
                navigateTo("vista-admin");
            } else if (isCliente()) {
                navigateTo("vista-cliente");
            } else {
                openModal("modal-login");
            }
            window.scrollTo({ top: 0, behavior: "smooth" });
        });

        document.querySelectorAll(".btn-cotizar-origen").forEach((btn) => {
            btn.addEventListener("click", () => {
                const origen = btn.dataset.origen;
                document.getElementById("sim-origen").value = origen;
                document.getElementById("sim-destino").value = origen === "Lima" ? "Ica" : "Lima";
                actualizarSimuladorTarifa();
                navigateTo("vista-tarifario");
                window.scrollTo({ top: 0, behavior: "smooth" });
            });
        });

        document.getElementById("sim-origen").addEventListener("change", actualizarSimuladorTarifa);
        document.getElementById("sim-destino").addEventListener("change", actualizarSimuladorTarifa);
        document.querySelectorAll("#sim-pills .sim-pill").forEach((btn) => {
            btn.addEventListener("click", () => seleccionarTipoSimulador(btn.dataset.tipo));
        });
        document.getElementById("sim-prev-tipo").addEventListener("click", () => {
            const idx = TIPOS_ORDEN.indexOf(simTipoActual);
            seleccionarTipoSimulador(TIPOS_ORDEN[(idx - 1 + TIPOS_ORDEN.length) % TIPOS_ORDEN.length]);
        });
        document.getElementById("sim-next-tipo").addEventListener("click", () => {
            const idx = TIPOS_ORDEN.indexOf(simTipoActual);
            seleccionarTipoSimulador(TIPOS_ORDEN[(idx + 1) % TIPOS_ORDEN.length]);
        });
        document.getElementById("btn-usar-cotizacion").addEventListener("click", handleUsarCotizacion);
        document.getElementById("form-contacto").addEventListener("submit", handleContacto);

        document.getElementById("brand-home").addEventListener("click", (e) => {
            e.preventDefault();
            navigateTo("vista-inicio");
        });

        // Botones de modales y Hero
        document.getElementById("btn-open-registro").addEventListener("click", () => openModal("modal-registro"));
        document.getElementById("btn-hero-registro").addEventListener("click", () => openModal("modal-registro"));
        document.getElementById("btn-open-login").addEventListener("click", () => openModal("modal-login"));
        document.getElementById("btn-logout").addEventListener("click", handleLogout);

        document.getElementById("btn-hero-mis-envios").addEventListener("click", () => navigateTo("vista-cliente"));
        document.getElementById("btn-hero-admin").addEventListener("click", () => navigateTo("vista-admin"));

        document.getElementById("switch-to-registro").addEventListener("click", () => openModal("modal-registro"));
        document.getElementById("switch-to-login").addEventListener("click", () => openModal("modal-login"));

        document.querySelectorAll("[data-close-modal]").forEach((btn) => {
            btn.addEventListener("click", closeAllModals);
        });
        document.querySelectorAll(".modal-backdrop").forEach((backdrop) => {
            backdrop.addEventListener("click", (event) => {
                if (event.target === backdrop) closeAllModals();
            });
        });

        // Formularios auth y público
        document.getElementById("form-registro-cliente").addEventListener("submit", handleRegistroCliente);
        document.getElementById("form-login").addEventListener("submit", handleLogin);
        document.getElementById("form-rastreo").addEventListener("submit", handleRastreo);

        // Limitar campos de celular a solo 9 dígitos numéricos en tiempo real
        ["reg-telefono", "edit-cli-telefono"].forEach((id) => {
            const input = document.getElementById(id);
            if (input) {
                input.addEventListener("input", () => {
                    input.value = input.value.replace(/\D/g, "").slice(0, 9);
                });
            }
        });

        // Panel Cliente
        document.getElementById("form-crear-encomienda").addEventListener("submit", handleCrearEncomienda);
        document.getElementById("enc-agencia").addEventListener("change", actualizarTarifaFormularioEnvio);
        document.getElementById("enc-destino").addEventListener("change", actualizarTarifaFormularioEnvio);
        document.getElementById("enc-tipo").addEventListener("change", actualizarTarifaFormularioEnvio);
        document.getElementById("btn-refrescar-mis-envios").addEventListener("click", cargarMisEnvios);

        // Panel Admin (sub-tabs + buscadores + filtros por partición)
        document.querySelectorAll("#admin-subnav .admin-subtab").forEach((btn) => {
            btn.addEventListener("click", () => switchAdminTab(btn.dataset.adminTab));
        });
        document.getElementById("buscar-admin-clientes").addEventListener("input", renderTablaAdminClientes);
        document.getElementById("buscar-admin-encomiendas").addEventListener("input", renderTablaAdminEncomiendas);
        document.getElementById("btn-refrescar-admin-clientes").addEventListener("click", cargarAdminClientes);
        document.getElementById("btn-refrescar-admin-encomiendas").addEventListener("click", () => cargarAdminEncomiendas());
        document.getElementById("admin-encomiendas-filters").addEventListener("click", (event) => {
            const btn = event.target.closest(".filter-chip");
            if (btn) {
                cargarAdminEncomiendas(btn.dataset.adminNodo);
            }
        });
        document.getElementById("form-editar-cliente").addEventListener("submit", handleEditarCliente);
        document.getElementById("btn-cancelar-edit-cliente").addEventListener("click", cerrarFormularioEditarCliente);

        document.getElementById("tabla-admin-clientes").addEventListener("click", (event) => {
            const editBtn = event.target.closest(".btn-edit-cli");
            if (editBtn) {
                abrirFormularioEditarCliente(editBtn.dataset.id);
                return;
            }
            const delBtn = event.target.closest(".btn-del-cli");
            if (delBtn) {
                handleEliminarCliente(delBtn.dataset.id);
            }
        });

        document.getElementById("tabla-admin-encomiendas").addEventListener("click", (event) => {
            const row = event.target.closest("tr");
            if (!row) return;
            if (event.target.closest(".btn-save-enc")) {
                handleActualizarEncomienda(row);
            } else if (event.target.closest(".btn-del-enc")) {
                handleEliminarEncomienda(row);
            }
        });
    }

    document.addEventListener("DOMContentLoaded", async () => {
        initEvents();
        actualizarSimuladorTarifa();
        actualizarTarifaFormularioEnvio();
        await cargarSesionActual();
    });
})();
