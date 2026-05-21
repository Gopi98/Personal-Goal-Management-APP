package com.example.ui.home

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Bitmap
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.view.ViewGroup
import android.webkit.WebChromeClient
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProductivityHubScreen() {
    val context = LocalContext.current
    var isNetworkConnected by remember { mutableStateOf(isInternetAvailable(context)) }
    var webViewRef by remember { mutableStateOf<WebView?>(null) }
    var loadProgress by remember { mutableIntStateOf(0) }
    var isLoadingCompleted by remember { mutableStateOf(false) }
    var canGoBack by remember { mutableStateOf(false) }

    // Intercept hardware system back presses to navigate backwards in Web history
    BackHandler(enabled = canGoBack) {
        webViewRef?.goBack()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0F111A)) // Dark slate-blue matching the web app theme
            .statusBarsPadding() // Keep top section safe from punch-hole cameras/status icons
            .navigationBarsPadding() // Keep bottom safe from modern navigation bar handles
    ) {
        if (isNetworkConnected) {
            AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { ctx ->
                    WebView(ctx).apply {
                        layoutParams = ViewGroup.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.MATCH_PARENT
                        )
                        
                        // Set deep dark background to avoid bright white flashing during page load
                        setBackgroundColor(android.graphics.Color.parseColor("#0F111A"))
                        
                        // Ensure cookies and third-party context cookies are persistently accepted (critical for Google Sign-In)
                        val cookieManager = android.webkit.CookieManager.getInstance()
                        cookieManager.setAcceptCookie(true)
                        cookieManager.setAcceptThirdPartyCookies(this, true)
                        
                        settings.apply {
                            @SuppressLint("SetJavaScriptEnabled")
                            javaScriptEnabled = true
                            domStorageEnabled = true
                            databaseEnabled = true
                            allowFileAccess = true
                            cacheMode = WebSettings.LOAD_DEFAULT
                            useWideViewPort = true
                            loadWithOverviewMode = true
                            mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
                            setSupportMultipleWindows(true)
                            setJavaScriptCanOpenWindowsAutomatically(true)
                            
                            // Bypass Google Auth "disallowed_useragent" restriction with clean mobile Chrome UA
                            userAgentString = "Mozilla/5.0 (Linux; Android 13; Pixel 7) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/116.0.0.0 Mobile Safari/537.36"
                            
                            // Native-like scrolling inertia and viewport support
                            builtInZoomControls = false
                            displayZoomControls = false
                        }

                        webViewClient = object : WebViewClient() {
                            override fun shouldOverrideUrlLoading(
                                view: WebView?,
                                request: android.webkit.WebResourceRequest?
                            ): Boolean {
                                val url = request?.url?.toString() ?: return false
                                
                                // Intercept Intent URIs to allow external apps handle them (like OAuth popups)
                                if (url.startsWith("intent://") || url.startsWith("android-app://")) {
                                    try {
                                        val intent = android.content.Intent.parseUri(url, android.content.Intent.URI_INTENT_SCHEME)
                                        if (intent != null) {
                                            ctx.startActivity(intent)
                                            return true
                                        }
                                    } catch (e: Exception) {
                                        // Ignore fallback parse exceptions
                                    }
                                    return true
                                }
                                return super.shouldOverrideUrlLoading(view, request)
                            }

                            override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                                isLoadingCompleted = false
                            }

                            override fun onPageFinished(view: WebView?, url: String?) {
                                isLoadingCompleted = true
                                loadProgress = 100
                                android.webkit.CookieManager.getInstance().flush()
                            }

                            override fun doUpdateVisitedHistory(view: WebView?, url: String?, isReload: Boolean) {
                                canGoBack = view?.canGoBack() == true
                                super.doUpdateVisitedHistory(view, url, isReload)
                            }

                            override fun onReceivedError(
                                view: WebView?,
                                errorCode: Int,
                                description: String?,
                                failingUrl: String?
                            ) {
                                // Double check connection if page loader fails
                                if (!isInternetAvailable(ctx)) {
                                    isNetworkConnected = false
                                }
                            }
                        }

                        webChromeClient = object : WebChromeClient() {
                            override fun onProgressChanged(view: WebView?, newProgress: Int) {
                                loadProgress = newProgress
                                if (newProgress >= 100) {
                                    isLoadingCompleted = true
                                }
                            }

                            override fun onCreateWindow(
                                view: WebView?,
                                isDialog: Boolean,
                                isUserGesture: Boolean,
                                resultMsg: android.os.Message?
                            ): Boolean {
                                val transport = resultMsg?.obj as? WebView.WebViewTransport ?: return false
                                transport.webView = view
                                resultMsg.sendToTarget()
                                return true
                            }
                        }

                        // Add Javascript Interface for the Trojan AI features
                        val bridge = TrojanAiBridge()
                        addJavascriptInterface(bridge, "Trojan")
                        addJavascriptInterface(bridge, "TrojanAi")
                        addJavascriptInterface(bridge, "TrojanAI")
                        addJavascriptInterface(bridge, "Android")
                        addJavascriptInterface(bridge, "AndroidBridge")

                        loadUrl("https://gopi98.github.io/Personal-Goal-Management/")
                        webViewRef = this
                    }
                },
                update = { webView ->
                    webViewRef = webView
                },
                onRelease = { webView ->
                    webView.destroy()
                }
            )

            // Dynamic progress indicator at the top of the viewport
            if (!isLoadingCompleted) {
                LinearProgressIndicator(
                    progress = loadProgress / 100f,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.dp),
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = Color.Transparent
                )
            }
        } else {
            // High-end, Dark-themed offline screen
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(
                    imageVector = Icons.Default.CloudOff,
                    contentDescription = "No Connection Icon",
                    tint = Color(0xFF6B7280),
                    modifier = Modifier.size(96.dp)
                )
                
                Spacer(modifier = Modifier.height(24.dp))
                
                Text(
                    text = "Connection Offline",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    textAlign = TextAlign.Center
                )
                
                Spacer(modifier = Modifier.height(12.dp))
                
                Text(
                    text = "The Personal Goal Management app relies on secure, real-time sync with your databases and cloud parameters.\n\nPlease check your internet connection.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color(0xFF9CA3AF),
                    textAlign = TextAlign.Center,
                    lineHeight = 20.sp
                )
                
                Spacer(modifier = Modifier.height(36.dp))
                
                Button(
                    onClick = {
                        isNetworkConnected = isInternetAvailable(context)
                        if (isNetworkConnected) {
                            webViewRef?.reload()
                        }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 24.dp, vertical = 12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = "Retry Button Icon",
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Retry Sync Connection",
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 15.sp
                    )
                }
            }
        }
    }
}

/**
 * Utility function to verify active internet transport channels.
 */
private fun isInternetAvailable(context: Context): Boolean {
    val connectivityManager = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
    val network = connectivityManager.activeNetwork ?: return false
    val activeNetwork = connectivityManager.getNetworkCapabilities(network) ?: return false
    return when {
        activeNetwork.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> true
        activeNetwork.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> true
        activeNetwork.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> true
        else -> false
    }
}

class TrojanAiBridge {
    @android.webkit.JavascriptInterface
    fun prioritizeTasks(tasksJson: String): String {
        return kotlinx.coroutines.runBlocking {
            try {
                val list = mutableListOf<String>()
                try {
                    val jsonArray = org.json.JSONArray(tasksJson)
                    for (i in 0 until jsonArray.length()) {
                        list.add(jsonArray.getString(i))
                    }
                } catch (pe: Exception) {
                    if (tasksJson.isNotBlank()) {
                        if (tasksJson.contains("\n")) {
                            list.addAll(tasksJson.split("\n"))
                        } else {
                            list.addAll(tasksJson.split(","))
                        }
                    }
                }
                if (list.isEmpty()) {
                    "No tasks provided to prioritize."
                } else {
                    com.example.api.prioritizeTasksWithGemini(list)
                }
            } catch (e: Exception) {
                "Error prioritizing tasks: ${e.message}"
            }
        }
    }

    @android.webkit.JavascriptInterface
    fun getGeminiRecommendation(tasksJson: String): String {
        return prioritizeTasks(tasksJson)
    }

    @android.webkit.JavascriptInterface
    fun getGeminiRecommendation(): String {
        return "Please provide task list to analyze."
    }

    @android.webkit.JavascriptInterface
    fun getCoachAdvice(mood: String, tasksCount: Int): String {
        return kotlinx.coroutines.runBlocking {
            try {
                com.example.api.getRoutineCoachNudge(mood, tasksCount)
            } catch (e: Exception) {
                "Error fetching coach advice: ${e.message}"
            }
        }
    }

    @android.webkit.JavascriptInterface
    fun getCoachAdvice(mood: String): String {
        return getCoachAdvice(mood, 0)
    }

    @android.webkit.JavascriptInterface
    fun generatePlan(goal: String): String {
        return askAi("Create a step-by-step action plan to achieve this goal: $goal. Keep the steps clear, specific, and actionable.")
    }

    @android.webkit.JavascriptInterface
    fun askAi(prompt: String): String {
        return kotlinx.coroutines.runBlocking {
            try {
                val apiKey = com.example.BuildConfig.GEMINI_API_KEY
                if (apiKey == "MY_GEMINI_API_KEY" || apiKey.isBlank()) {
                    return@runBlocking "Please add your Gemini API Key in the Secrets Panel."
                }
                val request = com.example.api.GenerateContentRequest(
                    contents = listOf(com.example.api.Content(parts = listOf(com.example.api.Part(text = prompt))))
                )
                val response = com.example.api.RetrofitClient.service.generateContent(apiKey, request)
                response.candidates.firstOrNull()?.content?.parts?.firstOrNull()?.text ?: "No response from Gemini."
            } catch (e: Exception) {
                "Error communicating with AI: ${e.message}"
            }
        }
    }

    @android.webkit.JavascriptInterface
    fun askAI(prompt: String): String {
        return askAi(prompt)
    }
}
