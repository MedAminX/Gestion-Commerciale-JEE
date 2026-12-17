<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ page import="java.util.List,java.util.Locale,java.math.BigDecimal,java.math.RoundingMode,tn.isg.gestioncommerciale.model.DashboardStats,tn.isg.gestioncommerciale.model.Produit,tn.isg.gestioncommerciale.model.BonLivraison,tn.isg.gestioncommerciale.model.Facture,tn.isg.gestioncommerciale.model.Reglement,tn.isg.gestioncommerciale.model.ModeReglement,tn.isg.gestioncommerciale.model.Role,tn.isg.gestioncommerciale.model.SessionUser,tn.isg.gestioncommerciale.model.StatutBL,tn.isg.gestioncommerciale.model.StatutFacture,tn.isg.gestioncommerciale.util.WebUtils" %>
<%!
    private String blStatusClass(StatutBL status) {
        if (status == null) return "badge-neutral";
        switch (status) {
            case BROUILLON: return "badge-neutral";
            case VALIDEE: return "badge-success";
            case ANNULEE: return "badge-danger";
            default: return "badge-neutral";
        }
    }
    private String blStatusLabel(StatutBL status) {
        if (status == null) return "—";
        switch (status) {
            case BROUILLON: return "Brouillon";
            case VALIDEE: return "Validée";
            case ANNULEE: return "Annulée";
            default: return "—";
        }
    }
    private String facStatusClass(StatutFacture status) {
        if (status == null) return "badge-neutral";
        switch (status) {
            case NON_REGLEE: return "badge-danger";
            case PARTIELLEMENT_REGLEE: return "badge-warning";
            case REGLEE: return "badge-success";
            default: return "badge-neutral";
        }
    }
    private String facStatusLabel(StatutFacture status) {
        if (status == null) return "—";
        switch (status) {
            case NON_REGLEE: return "Non réglée";
            case PARTIELLEMENT_REGLEE: return "Partiellement réglée";
            case REGLEE: return "Réglée";
            default: return "—";
        }
    }
    private String modeLabel(ModeReglement mode) {
        if (mode == null) return "—";
        switch (mode) {
            case ESPECES: return "Espèces";
            case CHEQUE: return "Chèque";
            case VIREMENT: return "Virement";
            case AUTRE: return "Autre";
            default: return mode.name();
        }
    }
    private double pctOf(BigDecimal part, BigDecimal max) {
        if (part == null || max == null || max.compareTo(BigDecimal.ZERO) <= 0) {
            return 0.0;
        }
        double val = part.multiply(BigDecimal.valueOf(100))
                .divide(max, 1, RoundingMode.HALF_UP)
                .doubleValue();
        return Math.min(100.0, Math.max(0.0, val));
    }
%>
<%
    DashboardStats dbStats = (DashboardStats) request.getAttribute("stats");
    if (dbStats == null) {
        dbStats = new DashboardStats();
    }
    @SuppressWarnings("unchecked")
    List<Produit> dbLowStock = (List<Produit>) request.getAttribute("lowStockProducts");
    @SuppressWarnings("unchecked")
    List<BonLivraison> dbRecentBl = (List<BonLivraison>) request.getAttribute("recentDeliveries");
    @SuppressWarnings("unchecked")
    List<Facture> dbRecentFac = (List<Facture>) request.getAttribute("recentInvoices");
    @SuppressWarnings("unchecked")
    List<Reglement> dbRecentReg = (List<Reglement>) request.getAttribute("recentPayments");

    SessionUser dbActor = WebUtils.getCurrentUser(request);
    Role dbRole = dbActor != null ? dbActor.getRole() : null;
    boolean dbCanCommercial = dbRole == Role.ADMINISTRATEUR || dbRole == Role.COMMERCIAL;
    boolean dbCanWarehouse = dbRole == Role.ADMINISTRATEUR || dbRole == Role.MAGASINIER;
    boolean dbCanFinance = dbRole == Role.ADMINISTRATEUR || dbRole == Role.COMPTABLE;

    // --- Calculations for SVG Donut Chart (Invoices Status) ---
    int totalInv = dbStats.getTotalFactures();
    double circum = 339.29; // 2 * PI * 54
    double paidLen = totalInv > 0 ? (dbStats.getFacturesReglees() * circum) / totalInv : 0.0;
    double partLen = totalInv > 0 ? (dbStats.getFacturesPartiellementReglees() * circum) / totalInv : 0.0;
    double unpaidLen = totalInv > 0 ? (dbStats.getFacturesStrictementNonReglees() * circum) / totalInv : 0.0;
    double recoveryRate = dbStats.calculateTauxRecouvrement();

    // --- Calculations for Comparative Financial Bars ---
    BigDecimal maxFin = dbStats.getMontantCommandesValideesTtc();
    if (dbStats.getMontantTotalFactureTtc().compareTo(maxFin) > 0) {
        maxFin = dbStats.getMontantTotalFactureTtc();
    }
    double barCmdPct = pctOf(dbStats.getMontantCommandesValideesTtc(), maxFin);
    double barFacPct = pctOf(dbStats.getMontantTotalFactureTtc(), maxFin);
    double barEncPct = pctOf(dbStats.getMontantTotalEncaisse(), maxFin);
    double barRestePct = pctOf(dbStats.getMontantResteAEncaisser(), maxFin);

    // --- Calculations for Payment Modes Bars ---
    BigDecimal totalPaid = dbStats.getMontantTotalEncaisse();
    double modeEspPct = pctOf(dbStats.getMontantEncaisseEspeces(), totalPaid);
    double modeChqPct = pctOf(dbStats.getMontantEncaisseCheque(), totalPaid);
    double modeVirPct = pctOf(dbStats.getMontantEncaisseVirement(), totalPaid);
    double modeAutPct = pctOf(dbStats.getMontantEncaisseAutre(), totalPaid);

    // --- Calculations for Orders Pipeline Bar ---
    int totalOrd = dbStats.getNombreCommandes();
    double ordDraftPct = totalOrd > 0 ? (dbStats.getCommandesBrouillon() * 100.0) / totalOrd : 0.0;
    double ordValPct = totalOrd > 0 ? (dbStats.getCommandesValidees() * 100.0) / totalOrd : 0.0;
    double ordPartPct = totalOrd > 0 ? (dbStats.getCommandesPartiellementLivrees() * 100.0) / totalOrd : 0.0;
    double ordLivPct = totalOrd > 0 ? (dbStats.getCommandesLivrees() * 100.0) / totalOrd : 0.0;
    double ordAnnPct = totalOrd > 0 ? (dbStats.getCommandesAnnulees() * 100.0) / totalOrd : 0.0;
%>
<!DOCTYPE html>
<html lang="fr">
<head>
    <%@ include file="/WEB-INF/views/common/head.jspf" %>
    <title>Tableau de bord | Gestion Commerciale</title>
    <style>
        .kpi-grid {
            display: grid;
            grid-template-columns: repeat(auto-fit, minmax(220px, 1fr));
            gap: 16px;
            margin-bottom: 20px;
        }
        .kpi-card {
            background: #ffffff;
            border: 1px solid #e2e8f0;
            border-radius: 10px;
            padding: 18px 20px;
            border-top: 4px solid #2563eb;
            box-shadow: 0 1px 3px rgba(15, 23, 42, 0.05);
        }
        .kpi-card.kpi-green { border-top-color: #16a34a; }
        .kpi-card.kpi-amber { border-top-color: #d97706; }
        .kpi-card.kpi-purple { border-top-color: #7c3aed; }
        .kpi-label {
            font-size: 0.82rem;
            font-weight: 600;
            text-transform: uppercase;
            letter-spacing: 0.03em;
            color: #64748b;
            margin-bottom: 8px;
        }
        .kpi-value {
            font-size: 1.65rem;
            font-weight: 700;
            color: #0f172a;
            line-height: 1.2;
            margin-bottom: 6px;
        }
        .kpi-sub {
            font-size: 0.85rem;
            color: #475569;
        }
        .charts-grid {
            display: grid;
            grid-template-columns: repeat(auto-fit, minmax(340px, 1fr));
            gap: 20px;
            margin-bottom: 20px;
        }
        .donut-wrapper {
            display: flex;
            align-items: center;
            justify-content: center;
            gap: 28px;
            flex-wrap: wrap;
            padding: 12px 0;
        }
        .donut-legend {
            display: flex;
            flex-direction: column;
            gap: 10px;
            min-width: 190px;
        }
        .legend-row {
            display: flex;
            align-items: center;
            justify-content: space-between;
            gap: 12px;
            font-size: 0.9rem;
        }
        .legend-dot {
            display: inline-block;
            width: 11px;
            height: 11px;
            border-radius: 50%;
            margin-right: 8px;
        }
        .bar-list {
            display: flex;
            flex-direction: column;
            gap: 14px;
            margin-top: 8px;
        }
        .bar-item-header {
            display: flex;
            justify-content: space-between;
            font-size: 0.88rem;
            margin-bottom: 5px;
            color: #1e293b;
        }
        .bar-track {
            width: 100%;
            height: 12px;
            background: #f1f5f9;
            border-radius: 999px;
            overflow: hidden;
        }
        .bar-fill {
            height: 100%;
            border-radius: 999px;
            transition: width 0.4s ease;
        }
        .stacked-bar {
            display: flex;
            width: 100%;
            height: 16px;
            border-radius: 999px;
            overflow: hidden;
            background: #f1f5f9;
            margin: 12px 0 14px 0;
        }
        .pipeline-legend {
            display: flex;
            flex-wrap: wrap;
            gap: 16px;
            font-size: 0.86rem;
            color: #334155;
        }
    </style>
</head>
<body>
<div class="app-layout">
    <%@ include file="/WEB-INF/views/common/sidebar.jspf" %>
    <div class="app-main">
        <%@ include file="/WEB-INF/views/common/header.jspf" %>
        <main class="main-content">
            <%@ include file="/WEB-INF/views/common/messages.jspf" %>
            <div class="page-header">
                <div>
                    <h1>Tableau de bord décisionnel</h1>
                    <p>Pilotage en temps réel des ventes, livraisons, facturations et encaissements.</p>
                </div>
                <div class="actions">
                    <% if (dbRole == Role.COMMERCIAL) { %>
                    <a class="btn btn-primary" href="${pageContext.request.contextPath}/commandes?action=new">+ Nouvelle commande</a>
                    <% } %>
                    <% if (dbRole == Role.MAGASINIER) { %>
                    <a class="btn btn-primary" href="${pageContext.request.contextPath}/livraisons">Préparer une livraison</a>
                    <% } %>
                    <% if (dbRole == Role.COMPTABLE) { %>
                    <a class="btn btn-primary" href="${pageContext.request.contextPath}/factures?action=new">+ Nouvelle facture</a>
                    <a class="btn btn-success" href="${pageContext.request.contextPath}/reglements?action=new">+ Nouveau règlement</a>
                    <% } %>
                </div>
            </div>

            <!-- 1. Top KPI Cards (Mandatory Indicators) -->
            <div class="kpi-grid">
                <div class="kpi-card">
                    <div class="kpi-label">Nombre de commandes</div>
                    <div class="kpi-value"><%= dbStats.getNombreCommandes() %></div>
                    <div class="kpi-sub">Dont <strong><%= dbStats.getCommandesValidees() + dbStats.getCommandesPartiellementLivrees() %></strong> en cours de livraison</div>
                </div>
                <div class="kpi-card kpi-green">
                    <div class="kpi-label">Montant des ventes (TTC)</div>
                    <div class="kpi-value"><%= dbStats.getMontantVentesTtc().toPlainString() %> DT</div>
                    <div class="kpi-sub">HT : <strong><%= dbStats.getMontantTotalFactureHt().toPlainString() %> DT</strong> | TVA : <strong><%= dbStats.getMontantTotalFactureTva().toPlainString() %> DT</strong></div>
                </div>
                <div class="kpi-card kpi-amber">
                    <div class="kpi-label">Factures non réglées</div>
                    <div class="kpi-value"><%= dbStats.getFacturesNonReglees() %></div>
                    <div class="kpi-sub">Reste à encaisser : <strong><%= dbStats.getMontantResteAEncaisser().toPlainString() %> DT</strong></div>
                </div>
                <div class="kpi-card kpi-purple">
                    <div class="kpi-label">Règlements enregistrés</div>
                    <div class="kpi-value"><%= dbStats.getReglementsEnregistres() %></div>
                    <div class="kpi-sub">Total encaissé : <strong><%= dbStats.getMontantTotalEncaisse().toPlainString() %> DT</strong></div>
                </div>
            </div>

            <!-- 2. Visual Charts Section (Pure SVG + CSS, Zero External Dependencies) -->
            <div class="charts-grid">
                <!-- Chart A: Comparative Financial Funnel -->
                <section class="card" aria-labelledby="chart-finance-title">
                    <div class="toolbar">
                        <h2 id="chart-finance-title">Analyse financière du cycle de vente</h2>
                        <span class="badge badge-info">DT TTC</span>
                    </div>
                    <div class="bar-list">
                        <div>
                            <div class="bar-item-header">
                                <span>Commandes engagées (Validées / Livrées)</span>
                                <strong><%= dbStats.getMontantCommandesValideesTtc().toPlainString() %> DT</strong>
                            </div>
                            <div class="bar-track">
                                <div class="bar-fill" style="width: <%= String.format(Locale.US, "%.1f", barCmdPct) %>%; background: #3b82f6;"></div>
                            </div>
                        </div>
                        <div>
                            <div class="bar-item-header">
                                <span>Chiffre d'affaires facturé</span>
                                <strong><%= dbStats.getMontantTotalFactureTtc().toPlainString() %> DT</strong>
                            </div>
                            <div class="bar-track">
                                <div class="bar-fill" style="width: <%= String.format(Locale.US, "%.1f", barFacPct) %>%; background: #6366f1;"></div>
                            </div>
                        </div>
                        <div>
                            <div class="bar-item-header">
                                <span>Montant réellement encaissé</span>
                                <strong><%= dbStats.getMontantTotalEncaisse().toPlainString() %> DT</strong>
                            </div>
                            <div class="bar-track">
                                <div class="bar-fill" style="width: <%= String.format(Locale.US, "%.1f", barEncPct) %>%; background: #16a34a;"></div>
                            </div>
                        </div>
                        <div>
                            <div class="bar-item-header">
                                <span>Créances clients (Reste à encaisser)</span>
                                <strong><%= dbStats.getMontantResteAEncaisser().toPlainString() %> DT</strong>
                            </div>
                            <div class="bar-track">
                                <div class="bar-fill" style="width: <%= String.format(Locale.US, "%.1f", barRestePct) %>%; background: #dc2626;"></div>
                            </div>
                        </div>
                    </div>
                </section>

                <!-- Chart B: SVG Donut Chart for Invoice Recovery -->
                <section class="card" aria-labelledby="chart-donut-title">
                    <div class="toolbar">
                        <h2 id="chart-donut-title">Statut des factures &amp; Recouvrement</h2>
                        <span class="badge badge-success"><%= String.format(Locale.US, "%.1f", recoveryRate) %>% encaissé</span>
                    </div>
                    <div class="donut-wrapper">
                        <svg width="144" height="144" viewBox="0 0 144 144" role="img" aria-label="Répartition des factures">
                            <circle cx="72" cy="72" r="54" fill="none" stroke="#e2e8f0" stroke-width="16"></circle>
                            <% if (totalInv > 0) { %>
                            <!-- Paid segment (Green) -->
                            <circle cx="72" cy="72" r="54" fill="none" stroke="#16a34a" stroke-width="16"
                                    stroke-dasharray="<%= String.format(Locale.US, "%.2f %.2f", paidLen, circum) %>"
                                    stroke-dashoffset="0" transform="rotate(-90 72 72)"></circle>
                            <!-- Partially paid segment (Amber) -->
                            <circle cx="72" cy="72" r="54" fill="none" stroke="#f59e0b" stroke-width="16"
                                    stroke-dasharray="<%= String.format(Locale.US, "%.2f %.2f", partLen, circum) %>"
                                    stroke-dashoffset="<%= String.format(Locale.US, "-%.2f", paidLen) %>" transform="rotate(-90 72 72)"></circle>
                            <!-- Unpaid segment (Red) -->
                            <circle cx="72" cy="72" r="54" fill="none" stroke="#dc2626" stroke-width="16"
                                    stroke-dasharray="<%= String.format(Locale.US, "%.2f %.2f", unpaidLen, circum) %>"
                                    stroke-dashoffset="<%= String.format(Locale.US, "-%.2f", paidLen + partLen) %>" transform="rotate(-90 72 72)"></circle>
                            <% } %>
                            <text x="72" y="69" text-anchor="middle" font-size="18" font-weight="700" fill="#0f172a"><%= String.format(Locale.US, "%.0f", recoveryRate) %>%</text>
                            <text x="72" y="87" text-anchor="middle" font-size="10" fill="#64748b">Recouvré</text>
                        </svg>
                        <div class="donut-legend">
                            <div class="legend-row">
                                <span><span class="legend-dot" style="background:#16a34a;"></span>Factures réglées</span>
                                <strong><%= dbStats.getFacturesReglees() %></strong>
                            </div>
                            <div class="legend-row">
                                <span><span class="legend-dot" style="background:#f59e0b;"></span>Partiellement réglées</span>
                                <strong><%= dbStats.getFacturesPartiellementReglees() %></strong>
                            </div>
                            <div class="legend-row">
                                <span><span class="legend-dot" style="background:#dc2626;"></span>Non réglées</span>
                                <strong><%= dbStats.getFacturesStrictementNonReglees() %></strong>
                            </div>
                            <div class="legend-row" style="border-top: 1px solid #e2e8f0; padding-top: 8px;">
                                <span>Total factures émises</span>
                                <strong><%= totalInv %></strong>
                            </div>
                        </div>
                    </div>
                </section>
            </div>

            <!-- 3. Orders Pipeline & Payment Methods Breakdown -->
            <div class="charts-grid">
                <section class="card" aria-labelledby="pipeline-title">
                    <div class="toolbar">
                        <h2 id="pipeline-title">Avancement des commandes</h2>
                        <span class="text-muted"><%= dbStats.getNombreClientsActifs() %> clients actifs / <%= dbStats.getNombreProduitsActifs() %> produits</span>
                    </div>
                    <div class="stacked-bar" title="Répartition des commandes par statut">
                        <div style="width: <%= String.format(Locale.US, "%.1f", ordDraftPct) %>%; background: #94a3b8;" title="Brouillons"></div>
                        <div style="width: <%= String.format(Locale.US, "%.1f", ordValPct) %>%; background: #3b82f6;" title="Validées"></div>
                        <div style="width: <%= String.format(Locale.US, "%.1f", ordPartPct) %>%; background: #f59e0b;" title="Partiellement livrées"></div>
                        <div style="width: <%= String.format(Locale.US, "%.1f", ordLivPct) %>%; background: #16a34a;" title="Livrées"></div>
                        <div style="width: <%= String.format(Locale.US, "%.1f", ordAnnPct) %>%; background: #ef4444;" title="Annulées"></div>
                    </div>
                    <div class="pipeline-legend">
                        <span><span class="legend-dot" style="background:#94a3b8;"></span>Brouillons : <strong><%= dbStats.getCommandesBrouillon() %></strong></span>
                        <span><span class="legend-dot" style="background:#3b82f6;"></span>Validées : <strong><%= dbStats.getCommandesValidees() %></strong></span>
                        <span><span class="legend-dot" style="background:#f59e0b;"></span>Part. livrées : <strong><%= dbStats.getCommandesPartiellementLivrees() %></strong></span>
                        <span><span class="legend-dot" style="background:#16a34a;"></span>Livrées : <strong><%= dbStats.getCommandesLivrees() %></strong></span>
                        <span><span class="legend-dot" style="background:#ef4444;"></span>Annulées : <strong><%= dbStats.getCommandesAnnulees() %></strong></span>
                    </div>
                    <dl class="detail-grid" style="margin-top: 16px;">
                        <div class="detail-item">
                            <dt>Bons de livraison validés</dt>
                            <dd><strong><%= dbStats.getBonsLivraisonValides() %></strong> <span class="text-muted">(<%= dbStats.getBonsLivraisonBrouillon() %> brouillons)</span></dd>
                        </div>
                        <div class="detail-item">
                            <dt>Alertes stock (&le; 5 unités)</dt>
                            <dd><strong><%= dbStats.getProduitsStockFaible() %></strong> produit(s)</dd>
                        </div>
                    </dl>
                </section>

                <section class="card" aria-labelledby="modes-chart-title">
                    <div class="toolbar">
                        <h2 id="modes-chart-title">Encaissements par mode de règlement</h2>
                        <span class="text-muted"><%= dbStats.getReglementsEnregistres() %> opération(s)</span>
                    </div>
                    <div class="bar-list">
                        <div>
                            <div class="bar-item-header">
                                <span>Espèces</span>
                                <strong><%= dbStats.getMontantEncaisseEspeces().toPlainString() %> DT (<%= String.format(Locale.US, "%.0f", modeEspPct) %>%)</strong>
                            </div>
                            <div class="bar-track">
                                <div class="bar-fill" style="width: <%= String.format(Locale.US, "%.1f", modeEspPct) %>%; background: #10b981;"></div>
                            </div>
                        </div>
                        <div>
                            <div class="bar-item-header">
                                <span>Chèque</span>
                                <strong><%= dbStats.getMontantEncaisseCheque().toPlainString() %> DT (<%= String.format(Locale.US, "%.0f", modeChqPct) %>%)</strong>
                            </div>
                            <div class="bar-track">
                                <div class="bar-fill" style="width: <%= String.format(Locale.US, "%.1f", modeChqPct) %>%; background: #2563eb;"></div>
                            </div>
                        </div>
                        <div>
                            <div class="bar-item-header">
                                <span>Virement bancaire</span>
                                <strong><%= dbStats.getMontantEncaisseVirement().toPlainString() %> DT (<%= String.format(Locale.US, "%.0f", modeVirPct) %>%)</strong>
                            </div>
                            <div class="bar-track">
                                <div class="bar-fill" style="width: <%= String.format(Locale.US, "%.1f", modeVirPct) %>%; background: #7c3aed;"></div>
                            </div>
                        </div>
                        <div>
                            <div class="bar-item-header">
                                <span>Autre mode</span>
                                <strong><%= dbStats.getMontantEncaisseAutre().toPlainString() %> DT (<%= String.format(Locale.US, "%.0f", modeAutPct) %>%)</strong>
                            </div>
                            <div class="bar-track">
                                <div class="bar-fill" style="width: <%= String.format(Locale.US, "%.1f", modeAutPct) %>%; background: #64748b;"></div>
                            </div>
                        </div>
                    </div>
                </section>
            </div>

            <!-- 4. Low Stock Alerts Table (if any) -->
            <% if (dbLowStock != null && !dbLowStock.isEmpty()) { %>
            <section class="card" aria-labelledby="low-stock-title">
                <div class="toolbar">
                    <h2 id="low-stock-title">Alertes de réapprovisionnement (Stock &le; 5)</h2>
                    <a class="btn btn-secondary btn-sm" href="${pageContext.request.contextPath}/produits">Gérer le stock</a>
                </div>
                <div class="table-wrap">
                    <table class="data-table">
                        <thead>
                            <tr>
                                <th scope="col">Référence</th>
                                <th scope="col">Désignation</th>
                                <th scope="col" class="number">PU HT (DT)</th>
                                <th scope="col" class="number">Stock actuel</th>
                                <th scope="col">Niveau</th>
                            </tr>
                        </thead>
                        <tbody>
                        <% for (Produit p : dbLowStock) { %>
                            <tr>
                                <td><strong><%= WebUtils.escapeHtml(p.getReference()) %></strong></td>
                                <td><%= WebUtils.escapeHtml(p.getDesignation()) %></td>
                                <td class="number"><%= p.getPrixHt().toPlainString() %></td>
                                <td class="number"><strong><%= p.getQuantiteStock() %></strong></td>
                                <td>
                                    <% if (p.getQuantiteStock() == 0) { %>
                                        <span class="badge badge-danger">Rupture de stock</span>
                                    <% } else { %>
                                        <span class="badge badge-warning">Stock faible</span>
                                    <% } %>
                                </td>
                            </tr>
                        <% } %>
                        </tbody>
                    </table>
                </div>
            </section>
            <% } %>

            <!-- 5. Recent Activity Tables -->
            <% if (dbCanWarehouse || dbCanCommercial) { %>
            <section class="card" aria-labelledby="recent-bl-title">
                <div class="toolbar">
                    <h2 id="recent-bl-title">Derniers bons de livraison</h2>
                    <a class="btn btn-secondary btn-sm" href="${pageContext.request.contextPath}/livraisons">Voir tous les BL</a>
                </div>
                <% if (dbRecentBl == null || dbRecentBl.isEmpty()) { %>
                    <p class="empty-state">Aucun bon de livraison enregistré.</p>
                <% } else { %>
                <div class="table-wrap">
                    <table class="data-table">
                        <thead>
                            <tr>
                                <th scope="col">N° BL</th>
                                <th scope="col">Date</th>
                                <th scope="col">Commande</th>
                                <th scope="col">Client</th>
                                <th scope="col" class="number">TTC (DT)</th>
                                <th scope="col">Statut</th>
                                <th scope="col">Action</th>
                            </tr>
                        </thead>
                        <tbody>
                        <% for (BonLivraison bl : dbRecentBl) { %>
                            <tr>
                                <td><strong><%= WebUtils.escapeHtml(bl.getNumero()) %></strong></td>
                                <td><%= bl.getDateBl() %></td>
                                <td><%= bl.getCommande() == null ? "—" : WebUtils.escapeHtml(bl.getCommande().getNumero()) %></td>
                                <td><%= (bl.getCommande() == null || bl.getCommande().getClient() == null) ? "—" : WebUtils.escapeHtml(bl.getCommande().getClient().getRaisonSociale()) %></td>
                                <td class="number"><%= bl.calculateTotalTtc().toPlainString() %></td>
                                <td><span class="badge <%= blStatusClass(bl.getStatut()) %>"><%= blStatusLabel(bl.getStatut()) %></span></td>
                                <td><a class="btn btn-secondary btn-sm" href="${pageContext.request.contextPath}/livraisons?action=details&amp;id=<%= bl.getIdBl() %>">Détails</a></td>
                            </tr>
                        <% } %>
                        </tbody>
                    </table>
                </div>
                <% } %>
            </section>
            <% } %>

            <% if (dbCanFinance || dbCanCommercial) { %>
            <section class="card" aria-labelledby="recent-inv-title">
                <div class="toolbar">
                    <h2 id="recent-inv-title">Dernières factures</h2>
                    <a class="btn btn-secondary btn-sm" href="${pageContext.request.contextPath}/factures">Voir toutes les factures</a>
                </div>
                <% if (dbRecentFac == null || dbRecentFac.isEmpty()) { %>
                    <p class="empty-state">Aucune facture enregistrée.</p>
                <% } else { %>
                <div class="table-wrap">
                    <table class="data-table">
                        <thead>
                            <tr>
                                <th scope="col">N° Facture</th>
                                <th scope="col">Date</th>
                                <th scope="col">Client</th>
                                <th scope="col" class="number">Total TTC (DT)</th>
                                <th scope="col" class="number">Reste à payer</th>
                                <th scope="col">Statut</th>
                                <th scope="col">Action</th>
                            </tr>
                        </thead>
                        <tbody>
                        <% for (Facture f : dbRecentFac) { %>
                            <tr>
                                <td><strong><%= WebUtils.escapeHtml(f.getNumero()) %></strong></td>
                                <td><%= f.getDateFacture() %></td>
                                <td><%= (f.getBonLivraison() == null || f.getBonLivraison().getCommande() == null || f.getBonLivraison().getCommande().getClient() == null) ? "—" : WebUtils.escapeHtml(f.getBonLivraison().getCommande().getClient().getRaisonSociale()) %></td>
                                <td class="number"><strong><%= f.getMontantTtc().toPlainString() %></strong></td>
                                <td class="number"><%= f.calculateResteAPayer().toPlainString() %></td>
                                <td><span class="badge <%= facStatusClass(f.getStatut()) %>"><%= facStatusLabel(f.getStatut()) %></span></td>
                                <td><a class="btn btn-secondary btn-sm" href="${pageContext.request.contextPath}/factures?action=details&amp;id=<%= f.getIdFacture() %>">Détails</a></td>
                            </tr>
                        <% } %>
                        </tbody>
                    </table>
                </div>
                <% } %>
            </section>
            <% } %>

            <% if (dbCanFinance) { %>
            <section class="card" aria-labelledby="recent-pay-title">
                <div class="toolbar">
                    <h2 id="recent-pay-title">Derniers règlements enregistrés</h2>
                    <a class="btn btn-secondary btn-sm" href="${pageContext.request.contextPath}/reglements">Voir tous les règlements</a>
                </div>
                <% if (dbRecentReg == null || dbRecentReg.isEmpty()) { %>
                    <p class="empty-state">Aucun règlement enregistré.</p>
                <% } else { %>
                <div class="table-wrap">
                    <table class="data-table">
                        <thead>
                            <tr>
                                <th scope="col">Réf.</th>
                                <th scope="col">Date</th>
                                <th scope="col">Facture</th>
                                <th scope="col">Client</th>
                                <th scope="col">Mode</th>
                                <th scope="col" class="number">Montant (DT)</th>
                            </tr>
                        </thead>
                        <tbody>
                        <% for (Reglement r : dbRecentReg) { %>
                            <tr>
                                <td><strong>#<%= r.getIdReglement() %></strong></td>
                                <td><%= r.getDateReglement() %></td>
                                <td><%= r.getFacture() == null ? "—" : WebUtils.escapeHtml(r.getFacture().getNumero()) %></td>
                                <td><%= (r.getFacture() == null || r.getFacture().getBonLivraison() == null || r.getFacture().getBonLivraison().getCommande() == null || r.getFacture().getBonLivraison().getCommande().getClient() == null) ? "—" : WebUtils.escapeHtml(r.getFacture().getBonLivraison().getCommande().getClient().getRaisonSociale()) %></td>
                                <td><span class="badge badge-info"><%= modeLabel(r.getModeReglement()) %></span></td>
                                <td class="number"><strong><%= r.getMontant().toPlainString() %></strong></td>
                            </tr>
                        <% } %>
                        </tbody>
                    </table>
                </div>
                <% } %>
            </section>
            <% } %>
        </main>
        <%@ include file="/WEB-INF/views/common/footer.jspf" %>
    </div>
</div>
</body>
</html>