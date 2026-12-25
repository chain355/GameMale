package com.gamemale.client

import android.os.Handler
import android.os.Looper
import android.util.Base64
import android.webkit.CookieManager
import android.webkit.WebView
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.Executors

/** 表单登录要提交的内容。密码只留在这次提交里，不写日志。 */
data class LoginInput(
    val username: String,
    val password: String,
    val questionId: String,
    val answer: String,
    val seccode: String,
    val secanswer: String,
    val remember: Boolean
)

/** 从登录页 DOM 读出来的表单结构。验证码图用 data URL，避免再请求一次换成另一张。 */
class LoginSheet(
    val ready: Boolean = false,
    val challenge: Boolean = false,
    val loggedIn: Boolean = false,
    val message: String = "",
    val questions: List<Pair<String, String>> = emptyList(),
    val seccodeUrl: String = "",
    val seccodeHash: String = "",
    val seccodePng: ByteArray? = null,
    val secqaaText: String = "",
    val secqaaHash: String = ""
)

/** 登录弹层要画的状态。验证码字节不参与结构相等，换图时整体替换这一份。 */
data class LoginUiModel(
    val native: Boolean = true,
    val formReady: Boolean = false,
    val status: String = "",
    val error: String? = null,
    val submitting: Boolean = false,
    val questions: List<Pair<String, String>> = emptyList(),
    val seccode: ByteArray? = null,
    val seccodeGen: Int = 0,
    val secqaa: String = "",
    val hasSeccode: Boolean = false,
    val hasSecqaa: Boolean = false
)

/**
 * 原生登录表单背后的网页内核：读 Discuz 登录页上的安全提问、验证码和验证问答，
 * 再把用户填的内容写回同一个表单提交。登录态落在 WebView 的 Cookie 里。
 */
object LoginGate {

    private val main = Handler(Looper.getMainLooper())
    private val pool = Executors.newSingleThreadExecutor { r ->
        Thread(r, "gm-login").apply { isDaemon = true }
    }

    const val LOGIN_URL = SITE + "member.php?mod=logging&action=login&mobile=no"

    val EXTRACT_JS: String = """
        (function(){
          function pack(o){ try { return JSON.stringify(o); } catch(e){ return '{"ready":false,"message":"解析失败"}'; } }
          try {
            var html = document.documentElement ? (document.documentElement.innerHTML || '') : '';
            var title = document.title || '';
            var challenge = title.indexOf('请稍候') >= 0 || title.indexOf('Just a moment') >= 0
              || html.indexOf('challenge-platform') >= 0 || html.indexOf('cf-browser-verification') >= 0
              || html.indexOf('challenges.cloudflare.com') >= 0;
            if (challenge) return pack({ready:false, challenge:true, logged:false, message:''});
            var form = document.querySelector('form[id^="loginform_"]')
              || document.querySelector('form[name="login"]')
              || document.querySelector('form[action*="action=login"]');
            function boxText(){
              var n = document.querySelector('#messagetext, .alert_error, [id^="returnmessage_"]');
              if (!n) return '';
              var copy = n.cloneNode(true);
              var noise = copy.querySelectorAll('script, style');
              for (var i = 0; i < noise.length; i++) noise[i].parentNode.removeChild(noise[i]);
              var p = copy.querySelector('p');
              var t = ((p && p.innerText) || copy.innerText || '').replace(/\s+/g, ' ').trim();
              t = t.replace(/点击这里返回上一页/g, '').replace(/返回上一页/g, '').trim();
              var cut = t.indexOf('if(');
              if (cut > 0) t = t.substring(0, cut).trim();
              if (t.length > 80) t = t.substring(0, 80);
              return t;
            }
            var message = boxText();
            if (!form) {
              var logged = html.indexOf('action=logout') >= 0;
              if (!message && (title.indexOf('无法打开') >= 0 || title.indexOf('无法访问') >= 0)) message = '网络连接失败，请重试';
              return pack({ready:false, challenge:false, logged:logged, message:message});
            }
            var questions = [];
            var sel = form.querySelector('select[name="questionid"]');
            if (sel) {
              for (var i = 0; i < sel.options.length; i++) {
                questions.push({id: sel.options[i].value || '', label: (sel.options[i].text || '').replace(/\s+/g, ' ').trim()});
              }
            }
            var img = document.querySelector('img[src*="seccode"]');
            var seccodeUrl = img ? (img.src || '') : '';
            var hashEl = form.querySelector('input[name="seccodehash"]');
            var seccodeHash = hashEl ? (hashEl.value || '') : '';
            var seccodeData = '';
            if (img && img.complete && img.naturalWidth > 0 && img.naturalHeight > 0) {
              try {
                var c = document.createElement('canvas');
                c.width = img.naturalWidth;
                c.height = img.naturalHeight;
                c.getContext('2d').drawImage(img, 0, 0);
                seccodeData = c.toDataURL('image/png');
              } catch (e) { seccodeData = ''; }
            }
            var qnode = document.querySelector('[id^="secqaa_"]');
            var secqaaText = qnode ? (qnode.innerText || '').replace(/\s+/g, ' ').trim() : '';
            var qh = form.querySelector('input[name="secqaahash"]');
            var secqaaHash = qh ? (qh.value || '') : '';
            return pack({
              ready:true, challenge:false, logged:false, message:message, questions:questions,
              seccodeUrl:seccodeUrl, seccodeHash:seccodeHash, seccodeData:seccodeData,
              secqaaText:secqaaText, secqaaHash:secqaaHash
            });
          } catch (e) {
            return pack({ready:false, challenge:false, logged:false, message:'读取登录页失败'});
          }
        })()
    """.trimIndent()

    fun submitJs(input: LoginInput): String {
        val payload = JSONObject()
            .put("username", input.username)
            .put("password", input.password)
            .put("questionid", input.questionId.ifBlank { "0" })
            .put("answer", input.answer)
            .put("seccode", input.seccode)
            .put("secanswer", input.secanswer)
            .put("remember", input.remember)
        return """
            (function(){
              var d = $payload;
              var form = document.querySelector('form[id^="loginform_"]')
                || document.querySelector('form[name="login"]')
                || document.querySelector('form[action*="action=login"]');
              if (!form) return 'noform';
              function setv(name, value) {
                var el = form.querySelector('[name="'+name+'"]');
                if (!el || value == null) return;
                el.value = value;
              }
              setv('username', d.username);
              setv('password', d.password);
              setv('questionid', d.questionid);
              setv('answer', d.answer);
              setv('seccodeverify', d.seccode);
              setv('secanswer', d.secanswer);
              var lf = form.querySelector('[name="loginfield"]');
              if (lf && !lf.value) lf.value = 'username';
              var ck = form.querySelector('[name="cookietime"]');
              if (ck) ck.checked = !!d.remember;
              var action = form.getAttribute('action') || '';
              action = action.replace(/([?&])inajax=1&?/g, '$1').replace(/[?&]$/, '');
              form.setAttribute('action', action);
              form.target = '';
              form.onsubmit = function(){ return true; };
              form.submit();
              return 'ok';
            })()
        """.trimIndent()
    }

    fun refreshJs(hash: String): String {
        val quoted = JSONObject.quote(hash)
        return """
            (function(){
              var hash = $quoted;
              if (hash && typeof updateseccode === 'function') { updateseccode(hash); return 'ok'; }
              var img = document.querySelector('img[src*="seccode"]');
              if (!img) return 'no';
              var src = img.src || '';
              if (src.indexOf('update=') >= 0) src = src.replace(/([?&])update=[^&]*/, '$1update=' + Math.random());
              else src += (src.indexOf('?') >= 0 ? '&' : '?') + 'update=' + Math.random();
              img.src = src;
              return 'img';
            })()
        """.trimIndent()
    }

    fun parse(raw: String?): LoginSheet {
        val text = unwrap(raw)
        if (text.isBlank()) return LoginSheet()
        val o = runCatching { JSONObject(text) }.getOrNull() ?: return LoginSheet()
        val arr = o.optJSONArray("questions")
        val questions = ArrayList<Pair<String, String>>()
        if (arr != null) {
            for (i in 0 until arr.length()) {
                val item = arr.optJSONObject(i) ?: continue
                val label = item.optString("label").trim()
                if (label.isEmpty()) continue
                questions.add(item.optString("id") to label)
            }
        }
        return LoginSheet(
            ready = o.optBoolean("ready"),
            challenge = o.optBoolean("challenge"),
            loggedIn = o.optBoolean("logged"),
            message = o.optString("message").trim(),
            questions = questions,
            seccodeUrl = o.optString("seccodeUrl"),
            seccodeHash = o.optString("seccodeHash"),
            seccodePng = decodeDataUrl(o.optString("seccodeData")),
            secqaaText = o.optString("secqaaText").trim(),
            secqaaHash = o.optString("secqaaHash")
        )
    }

    fun failureText(message: String): String? {
        var msg = message.trim()
        val scriptAt = listOf(msg.indexOf("if("), msg.indexOf("document.write"), msg.indexOf("<script"))
            .filter { it >= 0 }.minOrNull()
        if (scriptAt != null && scriptAt > 0) msg = msg.substring(0, scriptAt).trim()
        if (msg.isEmpty()) return null
        val ok = listOf("欢迎您回来", "登录成功", "现在将转入")
        if (ok.any { msg.contains(it) }) return null
        val keys = listOf("失败", "错误", "不正确", "验证码", "密码", "抱歉", "请填写", "不能为空", "无效", "过期", "网络连接")
        if (keys.any { msg.contains(it) }) return msg
        return null
    }

    /** 验证码画布被跨域拦住时，用同一份 Cookie 把图片再取一次。 */
    fun loadImage(url: String, ua: String, cb: (ByteArray?) -> Unit) {
        pool.execute {
            val bytes = runCatching {
                val conn = (URL(preferHttps(url)).openConnection() as HttpURLConnection).apply {
                    instanceFollowRedirects = true
                    connectTimeout = 15_000
                    readTimeout = 15_000
                    setRequestProperty("User-Agent", ua)
                    setRequestProperty("Referer", LOGIN_URL)
                    setRequestProperty("Accept", "image/avif,image/webp,image/*,*/*;q=0.8")
                    val cookie = CookieManager.getInstance().getCookie(url)
                        ?: CookieManager.getInstance().getCookie(SITE)
                    if (!cookie.isNullOrBlank()) {
                        setRequestProperty("Cookie", mergeDesktopCookie(cookie))
                    }
                }
                try {
                    val code = conn.responseCode
                    if (code !in 200..299) return@runCatching null
                    conn.inputStream.use { it.readBytes() }
                } finally {
                    conn.disconnect()
                }
            }.getOrNull()
            main.post { cb(bytes) }
        }
    }

    private fun decodeDataUrl(data: String): ByteArray? {
        val b64 = data.substringAfter("base64,", "")
        if (b64.isBlank()) return null
        return runCatching { Base64.decode(b64, Base64.DEFAULT) }.getOrNull()
    }

    /** 页面里出现 action=logout 就说明这次 WebView 已经是登录态。 */
    fun webHasLogout(web: WebView?, cb: (Boolean) -> Unit) {
        if (web == null) {
            cb(false)
            return
        }
        runCatching {
            web.evaluateJavascript(
                "(function(){try{return document.documentElement.innerHTML.indexOf('action=logout')>=0}catch(e){return false}})()"
            ) { v -> cb(v.contains("true")) }
        }.onFailure { cb(false) }
    }

    private fun unwrap(raw: String?): String {
        if (raw.isNullOrBlank() || raw == "null") return ""
        return runCatching { org.json.JSONTokener(raw).nextValue() as? String }.getOrNull() ?: raw
    }
}
