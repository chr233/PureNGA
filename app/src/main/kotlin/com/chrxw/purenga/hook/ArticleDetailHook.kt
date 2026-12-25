package com.chrxw.purenga.hook

import android.webkit.WebView
import com.chrxw.purenga.Constant
import com.chrxw.purenga.hook.base.IHook
import com.chrxw.purenga.utils.ExtensionUtils.findFirstMethodByName
import com.chrxw.purenga.utils.ExtensionUtils.findFirstMethodByNameE
import com.chrxw.purenga.utils.ExtensionUtils.log
import com.chrxw.purenga.utils.Helper
import com.chrxw.purenga.utils.ModuleAssets
import com.chrxw.purenga.utils.data.PageHighlight
import io.github.kyuubiran.ezxhelper.android.logging.Logger
import io.github.kyuubiran.ezxhelper.core.finder.FieldFinder
import io.github.kyuubiran.ezxhelper.xposed.dsl.HookFactory.`-Static`.createHook
import org.json.JSONArray
import java.lang.reflect.Field
import java.lang.reflect.Method
import java.util.WeakHashMap


/**
 * 开屏广告钩子
 */
class ArticleDetailHook : IHook {

    companion object {
        lateinit var clsArticleDetailActivity: Class<*>

        lateinit var clsArticleDetailFragment: Class<*>
        private lateinit var fidWebView: Field
        private lateinit var mtdArticleDetailFragmentGetActivity: Method

        var clsArticleDetailFragmentQ: Class<*>? = null

        lateinit var clsBaseFragment: Class<*>
        lateinit var fidThreadAuthor: Field
        lateinit var fidThreadAuthorId: Field

        private lateinit var clsPost: Class<*>
        private lateinit var mtdPostGetTid: Method
        private lateinit var mtdPostGetPid: Method
        private lateinit var mtdPostGetLou: Method
        private lateinit var mtdPostGetAuthorBean: Method
        private lateinit var mtdPostIsAnonymous: Method

        lateinit var clsUserInfoBean: Class<*>
        lateinit var fidUserInfoUid: Field
        lateinit var fidUserInfoUserName: Field

        private fun replaceJs() {

        }
    }

    override fun init(classLoader: ClassLoader) {
        clsArticleDetailActivity =
            classLoader.loadClass("gov.pianzong.androidnga.activity.forumdetail.ArticleDetailActivity")

        clsArticleDetailFragment =
            classLoader.loadClass("gov.pianzong.androidnga.activity.forumdetail.ArticleDetailFragment")
        fidWebView =
            FieldFinder.fromClass(clsArticleDetailFragment).filterByName("mWebView").first()
        mtdArticleDetailFragmentGetActivity =
            findFirstMethodByNameE(clsArticleDetailFragment, "getActivity")

        try {
            clsArticleDetailFragmentQ =
                classLoader.loadClass("gov.pianzong.androidnga.activity.forumdetail.ArticleDetailFragment\$q")
        } catch (e: Throwable) {
            Logger.e(e)
        }

        clsBaseFragment = classLoader.loadClass("gov.pianzong.androidnga.activity.BaseFragment")
        fidThreadAuthor =
            FieldFinder.fromClass(clsBaseFragment).filterByName("mThreadAuthor").first()
        fidThreadAuthorId =
            FieldFinder.fromClass(clsBaseFragment).filterByName("mThreadAuthorId").first()

        clsPost = classLoader.loadClass("gov.pianzong.androidnga.model")
        mtdPostGetTid = findFirstMethodByNameE(clsPost, "getTid")
        mtdPostGetPid = findFirstMethodByNameE(clsPost, "getPid")
        mtdPostGetLou = findFirstMethodByNameE(clsPost, "getLou")
        mtdPostGetAuthorBean = findFirstMethodByNameE(clsPost, "getAuthorBean")
        mtdPostIsAnonymous = findFirstMethodByNameE(clsPost, "isAnonymous")

        clsUserInfoBean = classLoader.loadClass("gov.pianzong.androidnga.model.UserInfoDataBean")
        fidUserInfoUid = FieldFinder.fromClass(clsUserInfoBean).filterByName("mUID").first()
        fidUserInfoUserName =
            FieldFinder.fromClass(clsUserInfoBean).filterByName("mUserName").first()


    }

    override fun hook() {
        if (Helper.getSpBool(Constant.ENABLE_HIGHLIGHT_AUTHOR, false)) {

            val primaryPost =
                FieldFinder.fromClass(clsArticleDetailActivity).filterByName("primaryPost")
                    .firstOrNull()
            val pages = WeakHashMap<WebView, PageHighlight>()
            val script = ModuleAssets.readText(Constant.FILE_HIGHLIGHT)

            val placeholders = Regex("\\[POST_IDS\\]|\\[CUSTOM_JS\\]")

            fun applyHighlight(view: WebView, page: PageHighlight) {
                val postIds = page.ownerPostIds + page.anonymousPosts.mapNotNull { (pid, name) ->
                    pid.takeIf { name == page.anonymousName }
                }
                val idsJson = JSONArray(postIds).toString()
                val customJs = Helper.getSpStr(Constant.CUSTOM_POST_JS, null).orEmpty()
                view.evaluateJavascript(placeholders.replace(script) {
                    if (it.value == "[POST_IDS]") idsJson else customJs
                }, null)
            }

            findFirstMethodByName(clsArticleDetailFragment, "finishLoad")?.createHook {
                after {
                    val fragment = it.thisObject
                    val view = fidWebView.get(fragment) as? WebView ?: return@after
                    val posts = (it.args[0] as? List<*>).orEmpty().filterNotNull()
                    val threadId =
                        posts.firstOrNull()?.let { post -> mtdPostGetTid.invoke(post) as? String }
                            ?.takeUnless(String::isBlank)
                    val ownerName = (fidThreadAuthor.get(fragment) as? String).orEmpty().trim()
                    val ownerId = (fidThreadAuthorId.get(fragment) as? String)?.takeIf { id ->
                        id.isNotBlank() && id != "0" && id != "-1"
                    }
                    val anonymousToken = ownerName.takeIf { name -> name.startsWith("#anony_") }
                    val anonymousId =
                        ownerId?.takeIf { id -> id.toLongOrNull()?.let { it < -1 } == true }
                    val ownerPostIds = mutableSetOf<String>()
                    val anonymousPosts = mutableListOf<Pair<String, String>>()
                    var anonymousName: String? = null

                    for (post in posts) {
                        val pid =
                            (mtdPostGetPid.invoke(post) as? String)?.takeUnless(String::isBlank)
                                ?: continue
                        val isFirstPost = mtdPostGetLou.invoke(post) == "0"
                        if (isFirstPost) ownerPostIds += pid

                        val user = mtdPostGetAuthorBean.invoke(post) ?: continue
                        val uid = fidUserInfoUid.get(user) as? String
                        val name = (fidUserInfoUserName.get(user) as? String).orEmpty().trim()
                        if (anonymousToken == null) {
                            if ((ownerId != null && uid == ownerId) || (ownerId == null && ownerName.isNotEmpty() && name == ownerName)) {
                                ownerPostIds += pid
                            }
                        } else {
                            if (name == anonymousToken || uid == anonymousToken || (anonymousId != null && uid == anonymousId)) {
                                ownerPostIds += pid
                            }
                            if (name.isNotEmpty() && !name.startsWith("#anony_")) {
                                if (isFirstPost) {
                                    anonymousName = name
                                }
                                if (isFirstPost || mtdPostIsAnonymous.invoke(post) != false) {
                                    anonymousPosts += pid to name
                                }
                            }
                        }
                    }

                    if (anonymousToken != null && threadId != null) {
                        if (anonymousName == null && primaryPost != null) {
                            val activity = mtdArticleDetailFragmentGetActivity.invoke(fragment)
                            val firstPost = activity?.takeIf(clsArticleDetailActivity::isInstance)
                                ?.let(primaryPost::get)
                            if (firstPost != null && mtdPostGetTid.invoke(firstPost) == threadId && mtdPostGetLou.invoke(
                                    firstPost
                                ) == "0"
                            ) {
                                val firstAuthor = mtdPostGetAuthorBean.invoke(firstPost)
                                anonymousName =
                                    (firstAuthor?.let(fidUserInfoUserName::get) as? String)?.trim()
                                        ?.takeIf { name -> name.isNotEmpty() && !name.startsWith("#anony_") }
                            }
                        }
                        val relatedPages = pages.filterValues { page ->
                            page.threadId == threadId && page.anonymousToken == anonymousToken
                        }
                        anonymousName =
                            anonymousName ?: relatedPages.values.firstNotNullOfOrNull { page ->
                                page.anonymousName
                            }
                        if (anonymousName != null) {
                            for ((otherView, page) in relatedPages) {
                                if (otherView !== view && page.anonymousName != anonymousName) {
                                    page.anonymousName = anonymousName
                                    applyHighlight(otherView, page)
                                }
                            }
                        }
                    }

                    val page = PageHighlight(
                        threadId,
                        anonymousToken,
                        ownerPostIds.toList(),
                        anonymousPosts,
                        anonymousName
                    )
                    pages[view] = page
                    applyHighlight(view, page)
                }
            }

            findFirstMethodByName(clsArticleDetailFragment, "onDetach")?.createHook {
                before {
                    (fidWebView.get(it.thisObject) as? WebView)?.let { view -> pages.remove(view) }
                }
            }

            clsArticleDetailFragmentQ?.let { clazz ->
                findFirstMethodByName(clazz, "onPageFinished")?.createHook {
                    after {
                        it.log()
                        val view = it.args[0] as? WebView ?: return@after
                        pages[view]?.let { page -> applyHighlight(view, page) }
                    }
                }
            } ?: Logger.w("onPageFinished hook 失败")
        }
    }

    override var name = "ArticleDetailHook"
}

