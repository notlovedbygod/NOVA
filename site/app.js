(() => {
  const ua = navigator.userAgent;
  const isIos = /iPhone|iPad|iPod/.test(ua) || (/Macintosh/.test(ua) && navigator.maxTouchPoints > 1);
  const isAndroid = /Android/.test(ua);
  const device = isAndroid ? "android" : isIos ? "ios" : /Windows/.test(ua) ? "windows" : null;

  if (device) document.getElementById(device).classList.add("match");
  if (isAndroid || isIos) document.documentElement.classList.add("is-mobile");

  const english = !(navigator.language || "ru").toLowerCase().startsWith("ru");
  if (english) {
    document.documentElement.lang = "en";
    document.title = "Download NOVA";
    document.querySelectorAll("[data-en]").forEach((el) => { el.textContent = el.dataset.en; });
  }

  const time = document.querySelector("time[datetime]");
  if (time) {
    const date = new Date(time.getAttribute("datetime"));
    if (!Number.isNaN(date.getTime())) {
      time.textContent = date.toLocaleDateString(english ? undefined : "ru-RU", { day: "numeric", month: "long", year: "numeric" });
    }
  }

  const toast = document.querySelector(".toast");
  let hideTimer;
  const showToast = (text) => {
    toast.textContent = text;
    toast.classList.add("show");
    clearTimeout(hideTimer);
    hideTimer = setTimeout(() => toast.classList.remove("show"), 1800);
  };

  document.querySelectorAll(".sha[data-sha]").forEach((button) => {
    button.addEventListener("click", async () => {
      try {
        await navigator.clipboard.writeText(button.dataset.sha);
        showToast(english ? "SHA-256 copied" : "SHA-256 скопирован");
      } catch {
        showToast(button.dataset.sha);
      }
    });
  });
})();
