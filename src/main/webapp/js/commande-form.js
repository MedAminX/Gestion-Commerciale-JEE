"use strict";
(() => {
    const form = document.getElementById("order-form");
    const lines = document.getElementById("order-lines");
    const template = document.getElementById("order-line-template");
    const add = document.getElementById("add-order-line");
    const empty = document.getElementById("order-empty");
    const count = document.getElementById("order-line-count");
    if (!form || !lines || !template || !add || !empty || !count) return;
    const max = Math.min(200, Math.max(1, Number(form.dataset.maxLines) || 200));
    const rows = () => Array.from(lines.querySelectorAll("[data-order-line]"));
    function refresh() {
        const total = rows().length;
        count.textContent = `${total} / ${max} lignes`;
        empty.hidden = total !== 0;
        add.disabled = total >= max;
    }
    function addLine(focus = true) {
        if (rows().length >= max) return;
        const clone = template.content.cloneNode(true);
        const product = clone.querySelector("select[name='idProduit']");
        lines.appendChild(clone);
        refresh();
        if (focus && product) product.focus();
    }
    add.hidden = false;
    lines.querySelectorAll("[data-remove-line]").forEach(button => { button.hidden = false; });
    add.addEventListener("click", () => addLine());
    lines.addEventListener("click", event => {
        const remove = event.target.closest("[data-remove-line]");
        if (!remove || !lines.contains(remove)) return;
        const row = remove.closest("[data-order-line]");
        if (row) row.remove();
        refresh();
        add.focus();
    });
    if (rows().length === 0) addLine(false);
    refresh();
})();
