/*
// फोन की ऑफलाइन मेमोरी से डेटा लोड करना
function getSavedData() {
  return JSON.parse(
    localStorage.getItem("sos_offline_db") ||
      '{"pin":"1234","contacts":["","",""],"alerts":[]}'
  );
}

function loadUI() {
  const db = getSavedData();
  document.getElementById("p1").value = db.contacts[0] || "";
  document.getElementById("p2").value = db.contacts[1] || "";
  document.getElementById("p3").value = db.contacts[2] || "";

  const histDiv = document.getElementById("history");
  if (db.alerts.length > 0) {
    histDiv.innerHTML = db.alerts
      .slice()
      .reverse()
      .map(
        (a) =>
          `<div class="log-item"><b>${a.time}</b><br>${
            a.msg
          }<br>नंबर: ${a.numbers.join(", ")}</div>`
      )
      .join("");
  }
}
loadUI();

function saveContacts() {
  const p1 = document.getElementById("p1").value.trim();
  const p2 = document.getElementById("p2").value.trim();
  const p3 = document.getElementById("p3").value.trim();
  const enteredPin = document.getElementById("pin").value.trim();

  if (!p1) {
    alert("❌ कम से कम पहला नंबर (Primary) डालना जरूरी है!");
    return;
  }

  const db = getSavedData();
  // अगर पहले से नंबर सेव हैं तो PIN चेक करें
  if (db.contacts[0] && enteredPin !== db.pin) {
    alert("❌ गलत सुरक्षा PIN! सही PIN डालें (डिफ़ॉल्ट: 1234)");
    return;
  }

  if (enteredPin) db.pin = enteredPin;
  db.contacts = [p1, p2, p3];
  localStorage.setItem("sos_offline_db", JSON.stringify(db));
  alert("✅ तीनों नंबर फोन में सुरक्षित सेव हो गए!");
  loadUI();
}
function clearHistory() {
  const db = getSavedData();
  db.alerts = [];
  localStorage.setItem("sos_offline_db", JSON.stringify(db));
  loadUI();
}

function triggerSOS() {
  const db = getSavedData();
  const activeNumbers = db.contacts.filter((n) => n !== "");
  if (activeNumbers.length === 0) {
    alert("⚠️ पहले नीचे कम से कम 1 इमरजेंसी नंबर सेव करें!");
    return;
  }

  document.getElementById("status").innerText =
    "📍 GPS से सटीक लोकेशन निकाली जा रही है...";

  if (navigator.geolocation) {
    navigator.geolocation.getCurrentPosition(
      (pos) =>
        executeSOS(
          pos.coords.latitude.toFixed(6),
          pos.coords.longitude.toFixed(6),
          activeNumbers
        ),
      () => executeSOS("26.2389", "73.0243", activeNumbers),
      { enableHighAccuracy: true, timeout: 5000 }
    );
  } else {
    executeSOS("26.2389", "73.0243", activeNumbers);
  }
}

function executeSOS(lat, lon, numbers) {
  const mapLink = "https://google.com" + lat + "," + lon;
  const smsBody = "🆘 HELP ME! Emergency Alert. My Location: " + mapLink;

  const timeNow = new Date().toLocaleString();

  const db = getSavedData();
  db.alerts.push({ time: timeNow, msg: smsBody, numbers });
  localStorage.setItem("sos_offline_db", JSON.stringify(db));
  loadUI();

  document.getElementById(
    "status"
  ).innerHTML = `<b>🚨 SOS ACTIVATED!</b><br>इन नंबरों पर भेजा जा रहा है: <b>${numbers.join(
    ", "
  )}</b><br><a href="${mapLink}" target="_blank">📍 Google Maps लोकेशन देखें</a>`;

  // बिना इंटरनेट के सीधे फोन का SMS बॉक्स खोलना
  function executeSOS(lat, lon, numbers) {
    const mapLink = "https://google.com/maps?q=" + lat + "," + lon; // Google Maps link fix
    const smsBody =
      "🆘 HELP ME! Emergency Alert. My Location: " + mapLink;

    const timeNow = new Date().toLocaleString();

    const db = getSavedData();
    db.alerts.push({ time: timeNow, msg: smsBody, numbers });
    localStorage.setItem("sos_offline_db", JSON.stringify(db));
    loadUI();

    document.getElementById(
      "status"
    ).innerHTML = `<b>🚨 SOS ACTIVATED!</b><br>इन नंबरों पर भेजा जा रहा है: <b>${numbers.join(
      ", "
    )}</b><br><a href="${mapLink}" target="_blank">📍 Google Maps लोकेशन देखें</a>`;

    // बिना इंटरनेट के सीधे फोन का SMS बॉक्स खोलना
    setTimeout(() => {
      window.location.href =
        "sms:" + numbers[0] + "?body=" + encodeURIComponent(smsBody);
    }, 500); // Thoda delay taaki UI update ho jaye
  }
}*/
// फोन की ऑफलाइन मेमोरी से डेटा लोड करना
function getSavedData() {
  return JSON.parse(
    localStorage.getItem("sos_offline_db") ||
      '{"pin":"1234","contacts":["","",""],"alerts":[]}'
  );
}

function loadUI() {
  const db = getSavedData();
  document.getElementById("p1").value = db.contacts[0] || "";
  document.getElementById("p2").value = db.contacts[1] || "";
  document.getElementById("p3").value = db.contacts[2] || "";

  const histDiv = document.getElementById("history");
  if (db.alerts && db.alerts.length > 0) {
    histDiv.innerHTML = db.alerts
      .slice()
      .reverse()
      .map(
        (a) =>
          `<div class="log-item"><b>${a.time}</b><br>${a.msg}<br>नंबर: ${(
            a.numbers || []
          ).join(", ")}</div>`
      )
      .join("");
  } else {
    histDiv.innerHTML = "कोई पुराना अलर्ट नहीं है।";
  }
}
loadUI();

function saveContacts() {
  const p1 = document.getElementById("p1").value.trim();
  const p2 = document.getElementById("p2").value.trim();
  const p3 = document.getElementById("p3").value.trim();
  const enteredPin = document.getElementById("pin").value.trim();

  if (!p1) {
    alert("❌ कम से कम पहला नंबर (Primary) डालना जरूरी है!");
    return;
  }

  const db = getSavedData();
  if (db.contacts[0] && enteredPin !== db.pin) {
    alert("❌ गलत सुरक्षा PIN! सही PIN डालें (डिफ़ॉल्ट: 1234)");
    return;
  }

  if (enteredPin) db.pin = enteredPin;
  db.contacts = [p1, p2, p3];
  localStorage.setItem("sos_offline_db", JSON.stringify(db));
  alert("✅ तीनों नंबर फोन में सुरक्षित सेव हो गए!");
  loadUI();
}
function resetPin() {
  // Confirm karo ki wo sach me reset karna chahta hai
  const confirmReset = confirm(
    "Kya aap PIN reset karna chahte hain? Aapke saare emergency numbers safe rahenge, sirf PIN wapas 1234 ho jayega."
  );

  if (confirmReset) {
    const db = getSavedData();
    db.pin = "1234"; // PIN wapas default par set karo
    localStorage.setItem("sos_offline_db", JSON.stringify(db));

    alert(
      "✅ PIN reset हो गया है! अब आप डिफ़ॉल्ट PIN '1234' use करके नंबर बदल सकते हैं।"
    );

    // Input field खाली कर दें
    document.getElementById("pin").value = "";
  }
}

function triggerSOS() {
  const db = getSavedData();
  const activeNumbers = db.contacts.filter((n) => n !== "");
  if (activeNumbers.length === 0) {
    alert("⚠️ पहले नीचे कम से कम 1 इमरजेंसी नंबर सेव करें!");
    return;
  }

  document.getElementById("status").innerText =
    "📍 GPS से सटीक लोकेशन निकाली जा रही है...";

  if (navigator.geolocation) {
    navigator.geolocation.getCurrentPosition(
      (pos) =>
        executeSOS(
          pos.coords.latitude.toFixed(6),
          pos.coords.longitude.toFixed(6),
          activeNumbers
        ),
      () => executeSOS("26.2389", "73.0243", activeNumbers),
      { enableHighAccuracy: true, timeout: 5000 }
    );
  } else {
    executeSOS("26.2389", "73.0243", activeNumbers);
  }
}
/*
function executeSOS(lat, lon, numbers) {
  const mapLink = `https://www.google.com/maps?q=${lat},${lon}`;
  const smsBody = "🆘 HELP ME! Emergency Alert. My Location: " + mapLink;
  const timeNow = new Date().toLocaleString();

  const db = getSavedData();
  db.alerts.push({ time: timeNow, msg: smsBody, numbers: numbers });
  localStorage.setItem("sos_offline_db", JSON.stringify(db));
  loadUI();

  // UI me status update aur SMS ka direct link dikhana
  document.getElementById("status").innerHTML = `
                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                              <b>🚨 SOS ACTIVATED!</b><br>
                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                        इन नंबरों पर भेजा जा रहा है: <b>${numbers.join(
                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                          ", "
                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                        )}</b><br>
                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                  <a href="${mapLink}" target="_blank" style="color:#00ff00; font-weight:bold;">📍 Google Maps लोकेशन देखें</a><br><br>
                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                            <a href="sms:${
                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                              numbers[0]
                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                            }?body=${encodeURIComponent(
          smsBody
        )}" style="display:inline-block; background:#ff1a1a; color:white; padding:10px 15px; border-radius:5px; text-decoration:none; font-weight:bold;">📩 SMS भेजने के लिए यहाँ क्लिक करें</a>
                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                    `;

  // Auto redirect try karna (iframe me block ho sakta hai)
  try {
    window.location.href = `sms:${numbers[0]}?body=${encodeURIComponent(
      smsBody
    )}`;
  } catch (e) {
    console.log(
      "Auto SMS open blocked by browser. User must click the button."
    );
  }
}*/
/*
function executeSOS(lat, lon, numbers) {
  const mapLink = `https://www.google.com/maps?q=${lat},${lon}`;
  const smsBody = "🆘 HELP ME!" + mapLink;
  const timeNow = new Date().toLocaleString();

  const db = getSavedData();
  db.alerts.push({ time: timeNow, msg: smsBody, numbers: numbers });
  localStorage.setItem("sos_offline_db", JSON.stringify(db));
  loadUI();

  // Saare numbers ko comma (,) se jodna, taaki ek sath sabko jaye
  const allNumbers = numbers.join(",");

  // UI me status update aur SMS ka direct link dikhana
  document.getElementById("status").innerHTML = `
                                                                                                                <b>🚨 SOS ACTIVATED!</b><br>
                                                                                                                           इन नंबरों पर भेजा जा रहा है: <b>${numbers.join(
                                                                                                                             ", "
                                                                                                                           )}</b><br>
                                                                                                                                     <a href="${mapLink}" target="_blank" style="color:#00ff00; font-weight:bold;">📍 Google Maps लोकेशन देखें</a><br><br>
                                                                                                                                               <a href="sms:${allNumbers}?body=${encodeURIComponent(
          smsBody
        )}" style="display:inline-block; background:#ff1a1a; color:white; padding:10px 15px; border-radius:5px; text-decoration:none; font-weight:bold;">📩 सभी को SMS भेजने के लिए यहाँ क्लिक करें</a>
                                                                                                                                                      `;

  // Auto redirect try karna (saare numbers ke sath)
  try {
    window.location.href = `sms:${allNumbers}?body=${encodeURIComponent(
      smsBody
    )}`;
  } catch (e) {
    console.log("Auto SMS open blocked.");
  }
}*/
function executeSOS(lat, lon, numbers) {
  const mapLink = `https://www.google.com/maps?q=${lat},${lon}`;
  // Message को छोटा रखा है ताकि Vi स्पैम न समझे
  const smsBody = "SOS HELP ME! Loc: " + mapLink;
  const timeNow = new Date().toLocaleString();

  const db = getSavedData();
  db.alerts.push({ time: timeNow, msg: smsBody, numbers: numbers });
  localStorage.setItem("sos_offline_db", JSON.stringify(db));
  loadUI();

  // सभी नंबरों को कॉमा (,) से जोड़ें - 1 क्लिक में सभी तक जाए
  const allNumbers = numbers.join(",");

  document.getElementById("status").innerHTML = `
                                                                                                                <b>🚨 SOS ACTIVATED!</b><br>
                                                                                                                           इन नंबरों पर भेजा जा रहा है: <b>${numbers.join(
                                                                                                                             ", "
                                                                                                                           )}</b><br>
                                                                                                                                     <a href="${mapLink}" target="_blank" style="color:#00ff00; font-weight:bold;">📍 Google Maps लोकेशन देखें</a><br><br>
                                                                                                                                               <a href="sms:${allNumbers}?body=${encodeURIComponent(
          smsBody
        )}" style="display:inline-block; background:#ff1a1a; color:white; padding:10px 15px; border-radius:5px; text-decoration:none; font-weight:bold;">📩 सभी को SMS भेजने के लिए यहाँ क्लिक करें</a>
                                                                                                                                                      `;

  // ऑटो रिडायरेक्ट (एक ही क्लिक में SMS ऐप खुलेगा)
  try {
    window.location.href = `sms:${allNumbers}?body=${encodeURIComponent(
      smsBody
    )}`;
  } catch (e) {
    console.log("Auto SMS खोलना ब्लॉक हो गया।");
  }
}

// ========================================================================
// नया फीचर: वॉल्यूम डाउन बटन 6 सेकंड दबाकर रखने पर SOS अलर्ट चालू करें
// ========================================================================
const HOLD_SECONDS = 6;
const HOLD_MS = HOLD_SECONDS * 1000;

let holdTimer = null;
let holdRaf = null;
let holdStartTime = 0;

const holdRing = document.getElementById("holdRing");
const holdPct = document.getElementById("holdPct");
const holdHint = document.getElementById("holdHint");

// क्या दबाई गई की वॉल्यूम डाउन है?
function isVolumeDownKey(e) {
  const k = (e.key || "").toLowerCase();
  return (
    k === "volumedown" ||
    k === "volume down" ||
    (e.code && e.code.toLowerCase().includes("volumedown"))
  );
}

// होल्ड को रद्द करें और UI रीसेट करें
function cancelHold() {
  if (holdTimer) {
    clearTimeout(holdTimer);
    holdTimer = null;
  }
  if (holdRaf) {
    cancelAnimationFrame(holdRaf);
    holdRaf = null;
  }
  holdStartTime = 0;
  if (holdRing) holdRing.style.display = "none";
  if (holdPct) {
    holdPct.style.display = "none";
    holdPct.textContent = "0%";
  }
  if (holdHint) holdHint.style.color = "#ffaaaa";
}

// होल्ड प्रोग्रेस अपडेट करें (रिंग + प्रतिशत)
function updateHoldProgress() {
  const elapsed = Date.now() - holdStartTime;
  const pct = Math.min(100, (elapsed / HOLD_MS) * 100);
  if (holdPct) {
    holdPct.style.display = "block";
    holdPct.textContent = Math.round(pct) + "%";
  }
  if (pct >= 100) {
    // 6 सेकंड पूरे हुए → SOS अलर्ट चालू करें
    cancelHold();
    triggerHoldSOS();
    return;
  }
  holdRaf = requestAnimationFrame(updateHoldProgress);
}

// होल्ड शुरू करें
function startHold() {
  if (holdTimer) return; // पहले से होल्ड चल रहा है
  holdStartTime = Date.now();
  if (holdRing) holdRing.style.display = "block";
  if (holdHint) holdHint.style.color = "#ff3333";
  holdTimer = setTimeout(() => {
    cancelHold();
    triggerHoldSOS();
  }, HOLD_MS);
  updateHoldProgress();
}

// होल्ड पूरा होने पर SOS ट्रिगर करें (वही फ्लो जो ऑन-स्क्रीन बटन का है)
function triggerHoldSOS() {
  const db = getSavedData();
  const activeNumbers = db.contacts.filter((n) => n !== "");
  if (activeNumbers.length === 0) {
    if (holdHint)
      holdHint.textContent = "⚠ पहले कम से कम 1 इमरजेंसी नंबर सेव करें!";
    setTimeout(() => {
      if (holdHint)
        holdHint.textContent =
          "⏱ वॉल्यूम डाउन दबाकर रखें 6 सेकंड → SOS अलर्ट";
    }, 2500);
    return;
  }
  if (holdHint)
    holdHint.textContent =
      "🚨 होल्ड पूरा हुआ - SOS अलर्ट चालू हो रहा है...";
  document.getElementById("status").innerText =
    "📍 होल्ड से लोकेशन निकाली जा रही है...";

  if (navigator.geolocation) {
    navigator.geolocation.getCurrentPosition(
      (pos) =>
        executeSOS(
          pos.coords.latitude.toFixed(6),
          pos.coords.longitude.toFixed(6),
          activeNumbers
        ),
      () => executeSOS("26.2389", "73.0243", activeNumbers),
      { enableHighAccuracy: true, timeout: 5000 }
    );
  } else {
    executeSOS("26.2389", "73.0243", activeNumbers);
  }
}

// कीबोर्ड / हार्डवेयर की इवेंट्स (वॉल्यूम डाउन)
window.addEventListener("keydown", (e) => {
  if (isVolumeDownKey(e)) startHold();
});
window.addEventListener("keyup", (e) => {
  if (isVolumeDownKey(e)) cancelHold();
});

// टैब छिपने या विंडो बाहर जाने पर होल्ड रद्द करें (गलत अलर्ट से बचाव)
window.addEventListener("blur", cancelHold);
document.addEventListener("visibilitychange", () => {
  if (document.hidden) cancelHold();
});
