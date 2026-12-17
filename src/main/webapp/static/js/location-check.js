/* ==========================================================================
   location-check.js · 定位校验（docs/05 第 3 章、docs/01 4.1）
   - 连续 3 次采样（间隔 1 秒），取 accuracy 最小的一次上报
   - enableHighAccuracy:true, timeout:10000, maximumAge:0
   - 判定权在服务端（Haversine），前端只负责采集与上报
   ========================================================================== */
(function (window, $) {
    'use strict';

    var SAMPLE_TIMES = 3;
    var SAMPLE_INTERVAL_MS = 1000;
    var OPTIONS = {
        enableHighAccuracy: true,
        timeout: 10000,
        maximumAge: 0
    };

    function sleep(ms) {
        return new Promise(function (resolve) { setTimeout(resolve, ms); });
    }

    /** 单次定位 */
    function getOnce() {
        return new Promise(function (resolve, reject) {
            if (!navigator.geolocation) {
                reject(new Error('当前浏览器不支持定位'));
                return;
            }
            navigator.geolocation.getCurrentPosition(function (pos) {
                resolve({
                    latitude: pos.coords.latitude,
                    longitude: pos.coords.longitude,
                    accuracy: pos.coords.accuracy
                });
            }, function (err) {
                var msg = '定位失败';
                if (err && err.code === 1) msg = '定位权限被拒绝，请在浏览器地址栏允许定位权限';
                else if (err && err.code === 2) msg = '无法获取位置信息';
                else if (err && err.code === 3) msg = '定位超时，请到窗边或室外重试';
                reject(new Error(msg));
            }, OPTIONS);
        });
    }

    /**
     * 连续 3 次采样，取 accuracy 最小的一次。
     * @param callback function(err, position)
     */
    function sample(callback) {
        var best = null;
        var lastError = null;
        var chain = Promise.resolve();

        for (var i = 0; i < SAMPLE_TIMES; i++) {
            (function (index) {
                chain = chain.then(function () {
                    return getOnce().then(function (pos) {
                        // 精度数值越小越准
                        if (!best || pos.accuracy < best.accuracy) {
                            best = pos;
                        }
                    }).catch(function (err) {
                        lastError = err;
                    });
                }).then(function () {
                    // 采样间隔 1 秒，避免首次定位未收敛导致误判
                    if (index < SAMPLE_TIMES - 1) {
                        return sleep(SAMPLE_INTERVAL_MS);
                    }
                    return null;
                });
            })(i);
        }

        chain.then(function () {
            if (best) {
                callback(null, best);
            } else {
                callback(lastError || new Error('定位失败'), null);
            }
        });
    }

    window.LocationCheck = {
        sample: sample,
        getOnce: getOnce
    };

})(window, window.jQuery);
