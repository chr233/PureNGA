(() => {
  'use strict';

  const postIds = new Set([POST_IDS]);
  const existing = window.__purengaAuthorHighlight;
  if (existing) {
    existing.update(postIds);
    return;
  }

  let highlightedPosts = postIds;

  function highlight() {
    for (const name of document.querySelectorAll('.columnItem[data-pid] .nameLine > a.uname')) {
      const post = name.closest('.columnItem[data-pid]');
      if (highlightedPosts.has(post.dataset.pid)) {
         name.classList.add("highlight");
      } else {
         name.classList.remove("highlight");
      }
    }
  }

  window.__purengaAuthorHighlight = {
    update(ids) {
      highlightedPosts = ids;
      highlight();
    },
  };
  new MutationObserver(highlight).observe(document, {childList: true, subtree: true});
  highlight();

  try {
    [CUSTOM_JS]
  } catch (err) {
    alert("自定义脚本错误: " + err);
  }
})();