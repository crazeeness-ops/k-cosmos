package com.kcosmos.kakao

import android.content.ActivityNotFoundException
import android.content.Intent
import android.util.Base64
import com.getcapacitor.JSObject
import com.getcapacitor.Plugin
import com.getcapacitor.PluginCall
import com.getcapacitor.PluginMethod
import com.getcapacitor.annotation.CapacitorPlugin
import com.kakao.sdk.auth.model.OAuthToken
import com.kakao.sdk.common.KakaoSdk
import com.kakao.sdk.common.model.ClientError
import com.kakao.sdk.common.model.ClientErrorCause
import com.kakao.sdk.share.ShareClient
import com.kakao.sdk.share.WebSharerClient
import com.kakao.sdk.template.model.Button
import com.kakao.sdk.template.model.Content
import com.kakao.sdk.template.model.FeedTemplate
import com.kakao.sdk.template.model.Link
import com.kakao.sdk.user.UserApiClient
import java.io.File

@CapacitorPlugin(name = "Kakao")
class KakaoPlugin : Plugin() {

    override fun load() {
        KakaoSdk.init(context, NATIVE_KEY)
    }

    private fun isCancel(e: Throwable?) =
        e is ClientError && e.reason == ClientErrorCause.Cancelled

    @PluginMethod
    fun login(call: PluginCall) {
        val act = activity ?: return call.reject("no activity")
        val users = UserApiClient.instance
        val done: (OAuthToken?, Throwable?) -> Unit = { token, err ->
            if (err != null) {
                if (isCancel(err)) call.reject("cancelled", "CANCELLED") else call.reject(err.message ?: "login failed")
            } else fetchMe(call, token)
        }
        act.runOnUiThread {
            if (users.isKakaoTalkLoginAvailable(act)) {
                users.loginWithKakaoTalk(act) { token, err ->
                    if (err != null && !isCancel(err)) users.loginWithKakaoAccount(act, callback = done)
                    else done(token, err)
                }
            } else users.loginWithKakaoAccount(act, callback = done)
        }
    }

    private fun fetchMe(call: PluginCall, token: OAuthToken?) {
        UserApiClient.instance.me { user, err ->
            if (err != null || user == null) return@me call.reject(err?.message ?: "profile failed")
            val p = user.kakaoAccount?.profile
            val r = JSObject()
            r.put("id", user.id?.toString() ?: "")
            r.put("nickname", p?.nickname ?: "")
            r.put("image", p?.thumbnailImageUrl ?: "")
            r.put("idToken", token?.idToken ?: "")
            call.resolve(r)
        }
    }

    @PluginMethod
    fun logout(call: PluginCall) {
        UserApiClient.instance.logout { _ -> call.resolve() }
    }

    /** title, desc, link, button, and either imageUrl or imageBase64 (PNG or JPEG data URL). */
    @PluginMethod
    fun share(call: PluginCall) {
        val title = call.getString("title") ?: "K-Cosmos"
        val desc = call.getString("desc") ?: ""
        val url = call.getString("link") ?: "https://crazeeness-ops.github.io/k-cosmos/"
        val btn = call.getString("button") ?: "게임 하기"
        val w = call.getInt("w") ?: 800
        val h = call.getInt("h") ?: 400
        val b64 = call.getString("imageBase64")
        if (b64 != null) {
            val f = File(context.cacheDir, "kakao-share.jpg")
            try { f.writeBytes(Base64.decode(b64.substringAfter(","), Base64.DEFAULT)) }
            catch (e: Exception) { return call.reject("image decode failed") }
            ShareClient.instance.uploadImage(f) { res, err ->
                val img = res?.infos?.original?.url
                if (err != null || img == null) call.reject(err?.message ?: "upload failed")
                else send(call, title, desc, img, url, btn, w, h)
            }
        } else send(call, title, desc, call.getString("imageUrl") ?: "", url, btn, w, h)
    }

    private fun send(call: PluginCall, title: String, desc: String, img: String, url: String, btn: String, w: Int, h: Int) {
        val link = Link(webUrl = url, mobileWebUrl = url)
        val tpl = FeedTemplate(
            content = Content(title = title, description = desc, imageUrl = img, imageWidth = w, imageHeight = h, link = link),
            buttons = listOf(Button(btn, link))
        )
        val act = activity ?: return call.reject("no activity")
        act.runOnUiThread {
            if (ShareClient.instance.isKakaoTalkSharingAvailable(act)) {
                ShareClient.instance.shareDefault(act, tpl) { result, err ->
                    if (err != null || result == null) call.reject(err?.message ?: "share failed")
                    else { act.startActivity(result.intent); call.resolve() }
                }
            } else {
                try {
                    act.startActivity(Intent(Intent.ACTION_VIEW, WebSharerClient.instance.makeDefaultUrl(tpl)))
                    call.resolve()
                } catch (e: ActivityNotFoundException) { call.reject("no browser") }
            }
        }
    }

    companion object {
        const val NATIVE_KEY = "ce851f671ba638e221678bfb5de23a27"
    }
}
