// ==UserScript==
// @name         隐私浏览器示例
// @namespace    privacy.browser.demo
// @version      1.0
// @description  演示用油猴脚本：显示访问徽章并演示 GM_* 存储接口。
// @match        https://*/*
// @grant        GM_setValue
// @grant        GM_getValue
// @run-at       document-end
// ==/UserScript==

(function() {
    'use strict';

    var count = GM_getValue("visits", 0);
    count = parseInt(count, 10) + 1;
    GM_setValue("visits", count);

    var badge = document.createElement("div");
    badge.textContent = "油猴脚本已生效 - 访问次数：" + count;
    badge.style.cssText = "position:fixed;right:12px;bottom:12px;z-index:99999;background:#2c3e50;color:#ffffff;padding:8px 14px;border-radius:6px;font:13px sans-serif;opacity:0.85;";
    document.body.appendChild(badge);
})();
