(() => {
  'use strict';

  const author = `[AUTHOR]`;

  let tries = 10;
  const t = setInterval(() => {
    highlight();
    if (tries-- == 0) {
      clearInterval(t);
    }
  }, 1000);

  window.addEventListener("load", highlight);
  window.addEventListener("DOMContentLoaded", highlight);

  function highlight() {
    const eleUsers = document.querySelectorAll('a.uname');
    for (const eleUser of eleUsers) {
      const userName = eleUser.textContent.trim();
      if (userName == author) {
        eleUser.style.color = "#00c853"
      }
    }
  }

  try {
    [CUSTOM_JS]
  } catch (err) {
    alert("自定义脚本错误: " + err);
  }
})();
