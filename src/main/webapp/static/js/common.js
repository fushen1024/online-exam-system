/* ==========================================================================
   在线考试系统 · 前端公共脚本
   - 统一 AJAX（自动携带 CSRF 令牌、统一解析 {code,message,data}）
   - Toast / 模态框 / 表单序列化等工具
   ========================================================================== */
(function (window, $) {
    'use strict';

    var ctx = (function () {
        var p = window.location.pathname || '';
        // 上下文路径：部署为 ROOT 时为空，否则为第一段
        var m = p.match(/^\/([^\/]+)\//);
        if (m && m[1] !== 'static' && m[1] !== 'admin' && m[1] !== 'teacher'
            && m[1] !== 'student' && m[1] !== 'auth') {
            return '/' + m[1];
        }
        return '';
    })();

    var Exam = {
        ctx: ctx,

        /** 拼接上下文路径 */
        url: function (path) {
            if (!path) return ctx + '/';
            if (/^https?:\/\//.test(path)) return path;
            return ctx + (path.charAt(0) === '/' ? path : '/' + path);
        },

        csrfToken: function () {
            var meta = document.querySelector('meta[name="csrf-token"]');
            return meta ? meta.getAttribute('content') : '';
        },

        /** 统一请求：返回 Promise，resolve(data)，reject({code,message}) */
        request: function (options) {
            var deferred = $.Deferred();
            var method = (options.method || 'GET').toUpperCase();
            var isJson = options.contentType === 'application/json';
            var headers = options.headers || {};
            if (method !== 'GET' && method !== 'HEAD') {
                headers['X-CSRF-Token'] = Exam.csrfToken();
            }
            if (options.ajax !== false) {
                headers['X-Requested-With'] = 'XMLHttpRequest';
            }

            var ajaxOpts = {
                url: Exam.url(options.url),
                method: method,
                headers: headers,
                dataType: options.dataType || 'json',
                timeout: options.timeout || 30000,
                success: function (res) {
                    if (res && typeof res === 'object' && 'code' in res) {
                        if (res.code === 0) {
                            deferred.resolve(res.data);
                        } else if (res.code === 401) {
                            Exam.toast('登录已过期，正在跳转登录页', 'warning');
                            setTimeout(function () { window.location.href = Exam.url('/login'); }, 800);
                            deferred.reject(res);
                        } else {
                            if (!options.silent) Exam.toast(res.message || '操作失败', 'error');
                            deferred.reject(res);
                        }
                    } else {
                        deferred.resolve(res);
                    }
                },
                error: function (xhr) {
                    var msg = '网络请求失败';
                    if (xhr && xhr.responseJSON && xhr.responseJSON.message) {
                        msg = xhr.responseJSON.message;
                    } else if (xhr && xhr.status === 0) {
                        msg = '网络连接异常，请检查网络';
                    } else if (xhr && xhr.status) {
                        msg = '请求失败（HTTP ' + xhr.status + '）';
                    }
                    if (!options.silent) Exam.toast(msg, 'error');
                    deferred.reject({ code: -1, message: msg });
                }
            };

            if (options.data !== undefined && options.data !== null) {
                if (isJson) {
                    ajaxOpts.contentType = 'application/json;charset=UTF-8';
                    ajaxOpts.data = JSON.stringify(options.data);
                } else if (options.data instanceof FormData) {
                    ajaxOpts.data = options.data;
                    ajaxOpts.processData = false;
                    ajaxOpts.contentType = false;
                } else {
                    ajaxOpts.data = options.data;
                }
            }

            $.ajax(ajaxOpts);
            return deferred.promise();
        },

        get: function (url, data, options) {
            return Exam.request($.extend({ url: url, method: 'GET', data: data }, options || {}));
        },

        post: function (url, data, options) {
            return Exam.request($.extend({ url: url, method: 'POST', data: data }, options || {}));
        },

        postJson: function (url, data, options) {
            return Exam.request($.extend({
                url: url, method: 'POST', data: data, contentType: 'application/json'
            }, options || {}));
        },

        /** Toast 提示 */
        toast: function (message, type, duration) {
            var $container = $('#toast-container');
            if (!$container.length) {
                $container = $('<div id="toast-container"></div>').appendTo('body');
            }
            var $toast = $('<div class="toast"></div>')
                .addClass(type || '')
                .text(message || '');
            $container.append($toast);
            setTimeout(function () {
                $toast.css('opacity', '0');
                setTimeout(function () { $toast.remove(); }, 250);
            }, duration || 2600);
        },

        success: function (msg) { Exam.toast(msg, 'success'); },
        error: function (msg) { Exam.toast(msg, 'error'); },
        warn: function (msg) { Exam.toast(msg, 'warning'); },

        /** 确认框（原生） */
        confirm: function (message) {
            return window.confirm(message);
        },

        /** 打开 / 关闭模态框 */
        openModal: function (id) { $('#' + id).addClass('show'); },
        closeModal: function (id) { $('#' + id).removeClass('show'); },

        /** 表单序列化为对象 */
        formData: function (formSelector) {
            var arr = $(formSelector).serializeArray();
            var data = {};
            $.each(arr, function (_, item) {
                if (data[item.name] !== undefined) {
                    if (!Array.isArray(data[item.name])) data[item.name] = [data[item.name]];
                    data[item.name].push(item.value);
                } else {
                    data[item.name] = item.value;
                }
            });
            return data;
        },

        /** HTML 转义 */
        escape: function (str) {
            if (str === null || str === undefined) return '';
            return String(str)
                .replace(/&/g, '&amp;')
                .replace(/</g, '&lt;')
                .replace(/>/g, '&gt;')
                .replace(/"/g, '&quot;')
                .replace(/'/g, '&#39;');
        },

        /** 日期时间格式化：支持 'yyyy-MM-dd HH:mm:ss' 与 ISO */
        formatTime: function (value) {
            if (!value) return '';
            return String(value).replace('T', ' ').replace(/\.\d+$/, '');
        },

        /** 解析服务端时间为 Date（兼容 'yyyy-MM-dd HH:mm:ss'） */
        parseTime: function (value) {
            if (!value) return null;
            var s = String(value).trim().replace(' ', 'T');
            var d = new Date(s);
            return isNaN(d.getTime()) ? null : d;
        },

        /** 渲染分页控件 */
        renderPagination: function ($el, page, size, total, onPage) {
            var totalPages = Math.ceil(total / size) || 1;
            var html = '<span class="info">共 ' + total + ' 条，第 ' + page + ' / ' + totalPages + ' 页</span>';
            html += '<a class="' + (page <= 1 ? 'disabled' : '') + '" data-page="1">首页</a>';
            html += '<a class="' + (page <= 1 ? 'disabled' : '') + '" data-page="' + (page - 1) + '">上一页</a>';
            var start = Math.max(1, page - 2);
            var end = Math.min(totalPages, start + 4);
            start = Math.max(1, end - 4);
            for (var i = start; i <= end; i++) {
                html += i === page
                    ? '<span class="current">' + i + '</span>'
                    : '<a data-page="' + i + '">' + i + '</a>';
            }
            html += '<a class="' + (page >= totalPages ? 'disabled' : '') + '" data-page="' + (page + 1) + '">下一页</a>';
            html += '<a class="' + (page >= totalPages ? 'disabled' : '') + '" data-page="' + totalPages + '">末页</a>';
            $el.html(html);
            $el.find('a').on('click', function () {
                var p = parseInt($(this).data('page'), 10);
                if (p >= 1 && p <= totalPages && p !== page) onPage(p);
            });
        },

        /** 轮询（返回可取消的句柄） */
        poll: function (fn, intervalMs) {
            var timer = setInterval(fn, intervalMs);
            return { stop: function () { clearInterval(timer); } };
        }
    };

    window.Exam = Exam;

    // 全局：模态框关闭
    $(document).on('click', '.modal-close, .modal-mask[data-dismiss]', function (e) {
        if (e.target === this) {
            $(this).closest('.modal-mask').removeClass('show');
        }
    });
    $(document).on('click', '.modal .modal-close', function () {
        $(this).closest('.modal-mask').removeClass('show');
    });

    // 全局：登出
    // 同一浏览器可同时登录教师端与学生端，退出时按当前页面角色精确退出，
    // 避免把另一端的登录态一起清掉。
    $(document).on('click', '[data-action="logout"]', function (e) {
        e.preventDefault();
        if (Exam.confirm('确定要退出登录吗？')) {
            var p = window.location.pathname || '';
            var role = '';
            if (p.indexOf('/teacher/') >= 0) role = 'TEACHER';
            else if (p.indexOf('/student/') >= 0) role = 'STUDENT';
            else if (p.indexOf('/admin/') >= 0) role = 'ADMIN';
            window.location.href = Exam.url('/auth/logout' + (role ? '?role=' + role : ''));
        }
    });

})(window, jQuery);
