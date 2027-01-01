/* Dashboard charts use browser SVG, so they also work without a CDN. */
(function () {
    const ns = 'http://www.w3.org/2000/svg';
    function node(tag, attrs, text) {
        const el = document.createElementNS(ns, tag);
        Object.entries(attrs || {}).forEach(([key, value]) => el.setAttribute(key, value));
        if (text != null) el.textContent = text;
        return el;
    }
    function label(svg, x, y, value, anchor) {
        svg.appendChild(node('text', { x, y, 'text-anchor': anchor || 'middle', fill: '#66776f', 'font-size': 11 }, value));
    }
    function compact(value) {
        return new Intl.NumberFormat('en', { notation: 'compact', maximumFractionDigits: 1 }).format(value);
    }
    function spending(container, labels, amounts) {
        const width = Math.max(260, container.clientWidth || 600), height = 230;
        const left = 54, right = width - 14, top = 14, bottom = 190;
        const values = amounts.map(v => Math.max(0, Number(v) || 0));
        const max = Math.max(1, ...values);
        const svg = node('svg', { viewBox: `0 0 ${width} ${height}`, width: '100%', height: height, role: 'img', 'aria-label': 'Event spending in TZS' });
        for (let i = 0; i <= 4; i++) {
            const y = bottom - (bottom - top) * i / 4;
            svg.appendChild(node('line', { x1: left, x2: right, y1: y, y2: y, stroke: '#e1e9e5' }));
            label(svg, left - 7, y + 4, compact(max * i / 4), 'end');
        }
        const points = values.map((v, i) => ({ x: values.length === 1 ? (left + right) / 2 : left + (right - left) * i / (values.length - 1), y: bottom - (bottom - top) * v / max }));
        const primary = getComputedStyle(document.documentElement).getPropertyValue('--ep-primary').trim() || '#176953';
        if (points.length === 1) {
            // A single event has no trend segment yet, so show its amount as a
            // lollipop from zero instead of leaving an easy-to-miss lone dot.
            svg.appendChild(node('line', {
                x1: points[0].x, x2: points[0].x,
                y1: bottom, y2: points[0].y,
                stroke: primary, 'stroke-width': 3, 'stroke-linecap': 'round'
            }));
            label(svg, points[0].x, Math.max(top + 12, points[0].y - 12), `TZS ${values[0].toLocaleString('en')}`);
        } else if (points.length > 1) {
            // Smooth the line while keeping it within the range of the data.
            const slopes = points.slice(1).map((p, i) => (p.y - points[i].y) / (p.x - points[i].x));
            const tangents = points.map((p, i) => {
                if (i === 0) return slopes[0];
                if (i === points.length - 1) return slopes[i - 1];
                const a = slopes[i - 1], b = slopes[i];
                return a * b <= 0 ? 0 : 2 * a * b / (a + b);
            });
            let line = `M ${points[0].x} ${points[0].y}`;
            for (let i = 1; i < points.length; i++) {
                const a = points[i - 1], b = points[i], dx = (b.x - a.x) / 3;
                line += ` C ${a.x + dx} ${a.y + tangents[i - 1] * dx}, ${b.x - dx} ${b.y - tangents[i] * dx}, ${b.x} ${b.y}`;
            }
            const defs = node('defs');
            const gradient = node('linearGradient', { id: 'spending-area-fill', x1: '0%', y1: '0%', x2: '0%', y2: '100%' });
            gradient.appendChild(node('stop', { offset: '0%', 'stop-color': primary, 'stop-opacity': 0.7 }));
            gradient.appendChild(node('stop', { offset: '100%', 'stop-color': primary, 'stop-opacity': 0.04 }));
            defs.appendChild(gradient);
            svg.appendChild(defs);
            const area = `${line} L ${points[points.length - 1].x} ${bottom} L ${points[0].x} ${bottom} Z`;
            svg.appendChild(node('path', { d: area, fill: 'url(#spending-area-fill)' }));
            svg.appendChild(node('path', { d: line, fill: 'none', stroke: primary, 'stroke-width': 2.5, 'stroke-linejoin': 'round', 'stroke-linecap': 'round' }));
        }
        points.forEach((p, i) => {
            if (points.length === 1) {
                svg.appendChild(node('circle', { cx: p.x, cy: p.y, r: 6, fill: primary, stroke: '#fff', 'stroke-width': 2 }));
            }
            const dot = node('circle', { cx: p.x, cy: p.y, r: 7, fill: 'transparent' });
            dot.appendChild(node('title', {}, `${labels[i]}: TZS ${values[i].toLocaleString('en')}`));
            svg.appendChild(dot);
            if (width >= 450 || points.length <= 4 || i % 2 === 0) {
                const name = String(labels[i] || '');
                const limit = Math.max(5, Math.floor((right - left) / Math.max(1, points.length) / 7));
                label(svg, p.x, 210, name.length > limit ? name.slice(0, limit - 1) + '…' : name);
            }
        });
        container.replaceChildren(svg);
    }
    function donut(container, categories) {
        const colors = ['#176953', '#0d0f14', '#d3d7e4', '#5c6cff', '#4b5563', '#9ca3b4'];
        const total = categories.reduce((sum, c) => sum + Math.max(0, Number(c.total) || 0), 0);
        const svg = node('svg', { viewBox: '0 0 156 156', width: '100%', height: '100%', role: 'img', 'aria-label': 'Budget breakdown' });
        const circumference = 2 * Math.PI * 65;
        let offset = 0;
        svg.appendChild(node('circle', { cx: 78, cy: 78, r: 65, fill: 'none', stroke: '#e1e9e5', 'stroke-width': 18 }));
        categories.forEach((c, i) => {
            const length = total ? Math.max(0, Number(c.total) || 0) / total * circumference : 0;
            const ring = node('circle', { cx: 78, cy: 78, r: 65, fill: 'none', stroke: colors[i % colors.length], 'stroke-width': 18, 'stroke-dasharray': `${length} ${circumference - length}`, 'stroke-dashoffset': -offset, transform: 'rotate(-90 78 78)' });
            svg.appendChild(ring); offset += length;
        });
        container.replaceChildren(svg);
    }
    window.renderDashboardCharts = function (labels, amounts, categories) {
        const area = document.getElementById('spendingAreaChart');
        const ring = document.getElementById('categoryDonutChart');
        if (area && labels.length) {
            const draw = () => spending(area, labels, amounts);
            draw();
            if (window.ResizeObserver) new ResizeObserver(draw).observe(area);
            else window.addEventListener('resize', draw);
        }
        if (ring && categories.length) donut(ring, categories);
    };
})();

// Spending area uses the EventPlanner primary color and real event totals.
