// Safe DOM helper utilities (never inject untrusted HTML via innerHTML)
function clearElement(el) {
  while (el.firstChild) el.removeChild(el.firstChild);
}

function createKvBox(key, value) {
  const box = document.createElement("div");
  box.className = "kv-box";
  const k = document.createElement("div");
  k.className = "kv-key";
  k.textContent = key;
  const v = document.createElement("div");
  v.className = "kv-val";
  v.textContent = value;
  box.appendChild(k);
  box.appendChild(v);
  return box;
}

function showError(container, message) {
  clearElement(container);
  const err = document.createElement("div");
  err.className = "error-box";
  err.textContent = message;
  container.appendChild(err);
}

// Tabs
document.querySelectorAll(".tab-btn").forEach((btn) => {
  btn.addEventListener("click", () => {
    const target = btn.dataset.tab;
    document.querySelectorAll(".tab-btn").forEach((b) => b.classList.remove("active"));
    document.querySelectorAll(".tool-pane").forEach((p) => p.classList.remove("active"));
    btn.classList.add("active");
    const pane = document.getElementById("pane-" + target);
    if (pane) pane.classList.add("active");
  });
});

// ---- 1. Real Offline IPv4 Subnet / CIDR Calculator ----
function ipv4ToUint(ip) {
  const parts = ip.split(".");
  if (parts.length !== 4) return null;
  let num = 0;
  for (const part of parts) {
    if (!/^\d{1,3}$/.test(part)) return null;
    const n = Number(part);
    if (n < 0 || n > 255) return null;
    num = (num * 256) + n;
  }
  return num >>> 0;
}

function uintToIpv4(u) {
  return [
    (u >>> 24) & 255,
    (u >>> 16) & 255,
    (u >>> 8) & 255,
    u & 255
  ].join(".");
}

function runSubnetCalc() {
  const raw = document.getElementById("subnet-input").value.trim();
  const out = document.getElementById("subnet-result");
  const parts = raw.split("/");
  const ipStr = parts[0].trim();
  const prefix = parts.length === 2 ? Number(parts[1].trim()) : 24;

  if (parts.length > 2 || !Number.isInteger(prefix) || prefix < 0 || prefix > 32) {
    showError(out, "CIDR prefix must be a whole number between /0 and /32.");
    return;
  }
  const ip = ipv4ToUint(ipStr);
  if (ip === null) {
    showError(out, "Enter a valid IPv4 address (e.g. 192.168.1.0/24).");
    return;
  }

  const mask = prefix === 0 ? 0 : ((0xffffffff << (32 - prefix)) >>> 0);
  const wildcard = (~mask) >>> 0;
  const network = (ip & mask) >>> 0;
  const broadcast = (network | wildcard) >>> 0;
  const total = prefix === 0 ? 4294967296 : Math.pow(2, 32 - prefix);
  const usable = prefix === 32 ? 1 : prefix === 31 ? 2 : Math.max(0, total - 2);
  const firstUsable = prefix >= 31 ? network : (network + 1) >>> 0;
  const lastUsable = prefix >= 31 ? broadcast : (broadcast - 1) >>> 0;

  const firstOctet = (ip >>> 24) & 255;
  const secondOctet = (ip >>> 16) & 255;
  const scope =
    firstOctet === 10 ||
    (firstOctet === 172 && secondOctet >= 16 && secondOctet <= 31) ||
    (firstOctet === 192 && secondOctet === 168)
      ? "Private (RFC 1918)"
      : firstOctet === 127
      ? "Loopback"
      : firstOctet === 169 && secondOctet === 254
      ? "Link-Local (APIPA)"
      : "Public Internet";

  clearElement(out);
  const grid = document.createElement("div");
  grid.className = "result-grid";
  grid.appendChild(createKvBox("Network Address", `${uintToIpv4(network)}/${prefix}`));
  grid.appendChild(createKvBox("Broadcast Address", uintToIpv4(broadcast)));
  grid.appendChild(createKvBox("Subnet Mask", uintToIpv4(mask)));
  grid.appendChild(createKvBox("Wildcard Mask", uintToIpv4(wildcard)));
  grid.appendChild(createKvBox("First Usable Host", uintToIpv4(firstUsable)));
  grid.appendChild(createKvBox("Last Usable Host", uintToIpv4(lastUsable)));
  grid.appendChild(createKvBox("Usable Hosts", usable.toLocaleString("en-US")));
  grid.appendChild(createKvBox("Scope", scope));
  out.appendChild(grid);
}

// ---- 2. Real Cloudflare DNS-over-HTTPS Lookup ----
function sanitizeHost(raw) {
  return raw
    .trim()
    .replace(/^https?:\/\//i, "")
    .split("/")[0]
    .split("?")[0]
    .split(":")[0]
    .trim();
}

const DNS_TYPE_NAMES = {
  1: "A", 2: "NS", 5: "CNAME", 6: "SOA", 12: "PTR", 15: "MX", 16: "TXT", 28: "AAAA"
};

async function runDnsLookup() {
  const host = sanitizeHost(document.getElementById("dns-input").value);
  const type = document.getElementById("dns-type").value;
  const out = document.getElementById("dns-result");
  if (!host) {
    showError(out, "Enter a domain name (e.g. example.com).");
    return;
  }
  clearElement(out);
  out.appendChild(createKvBox("Status", `Querying ${type} records for ${host} via DoH...`));

  try {
    const url = `https://cloudflare-dns.com/dns-query?name=${encodeURIComponent(host)}&type=${encodeURIComponent(type)}`;
    const resp = await fetch(url, { headers: { Accept: "application/dns-json" } });
    if (!resp.ok) throw new Error(`DoH returned HTTP ${resp.status}`);
    const data = await resp.json();
    clearElement(out);
    const answers = Array.isArray(data.Answer) ? data.Answer : [];
    if (answers.length === 0) {
      out.appendChild(createKvBox("Result", `No ${type} records returned for ${host}.`));
      return;
    }
    const list = document.createElement("div");
    list.className = "record-list";
    answers.slice(0, 16).forEach((rec) => {
      const label = `${DNS_TYPE_NAMES[rec.type] || "TYPE" + rec.type}${rec.TTL ? " • TTL " + rec.TTL + "s" : ""}`;
      list.appendChild(createKvBox(label, String(rec.data || "").replace(/\.$/, "")));
    });
    out.appendChild(list);
  } catch (err) {
    showError(out, `DNS query failed: ${err.message || "Network error"}`);
  }
}

// ---- 3. Real IP ASN & Domain RDAP Lookup ----
async function runIntelLookup(queryOverride) {
  const raw = queryOverride !== undefined
    ? queryOverride
    : document.getElementById("intel-input").value;
  const query = sanitizeHost(raw);
  const out = document.getElementById("intel-result");
  if (!query) {
    showError(out, "Enter a public IP address or domain name.");
    return;
  }
  clearElement(out);
  out.appendChild(createKvBox("Status", `Inspecting ${query}...`));

  const isIp = /^\d{1,3}(\.\d{1,3}){3}$/.test(query) || query.includes(":");
  try {
    const grid = document.createElement("div");
    grid.className = "result-grid";

    if (isIp) {
      const resp = await fetch(`https://ipwho.is/${encodeURIComponent(query)}`);
      const data = await resp.json();
      if (data.success === false) {
        throw new Error(data.message || "Private or invalid IP address.");
      }
      grid.appendChild(createKvBox("IP Address", data.ip || query));
      grid.appendChild(createKvBox("ASN", data.connection?.asn ? `AS${data.connection.asn}` : "—"));
      grid.appendChild(createKvBox("ISP", data.connection?.isp || "—"));
      grid.appendChild(createKvBox("Organization", data.connection?.org || "—"));
      grid.appendChild(createKvBox("Location", [data.city, data.region, data.country].filter(Boolean).join(", ") || "—"));
      grid.appendChild(createKvBox("Timezone", data.timezone?.id || "—"));
    } else {
      const resp = await fetch(`https://rdap.org/domain/${encodeURIComponent(query.toLowerCase())}`);
      if (!resp.ok) throw new Error(`RDAP returned HTTP ${resp.status}`);
      const data = await resp.json();
      let registrar = "—";
      if (Array.isArray(data.entities)) {
        const reg = data.entities.find((e) => Array.isArray(e.roles) && e.roles.includes("registrar"));
        const props = reg?.vcardArray?.[1];
        if (Array.isArray(props)) {
          const fn = props.find((p) => p[0] === "fn");
          if (fn && fn[3]) registrar = String(fn[3]);
        }
      }
      grid.appendChild(createKvBox("Domain", data.ldhName || query));
      grid.appendChild(createKvBox("Registrar", registrar));
      const events = Array.isArray(data.events) ? data.events.slice(0, 4) : [];
      events.forEach((ev) => {
        grid.appendChild(createKvBox(String(ev.eventAction || "Event"), String(ev.eventDate || "").slice(0, 10)));
      });
      if (Array.isArray(data.nameservers) && data.nameservers.length > 0) {
        grid.appendChild(createKvBox("Nameservers", data.nameservers.slice(0, 4).map((n) => n.ldhName).join(", ")));
      }
    }

    clearElement(out);
    out.appendChild(grid);
  } catch (err) {
    showError(out, `Lookup failed: ${err.message || "Network error"}`);
  }
}

async function lookupMyIp() {
  const out = document.getElementById("intel-result");
  try {
    const resp = await fetch("https://api.ipify.org?format=json");
    const data = await resp.json();
    if (data.ip) {
      document.getElementById("intel-input").value = data.ip;
      await runIntelLookup(data.ip);
    }
  } catch (err) {
    showError(out, "Could not detect public IP address.");
  }
}

// Wire listeners
document.getElementById("subnet-btn")?.addEventListener("click", runSubnetCalc);
document.getElementById("subnet-input")?.addEventListener("input", runSubnetCalc);
document.getElementById("dns-btn")?.addEventListener("click", runDnsLookup);
document.getElementById("intel-btn")?.addEventListener("click", () => runIntelLookup());
document.getElementById("myip-btn")?.addEventListener("click", lookupMyIp);

// Run default subnet calculation on load
if (document.getElementById("subnet-input")) {
  runSubnetCalc();
}
