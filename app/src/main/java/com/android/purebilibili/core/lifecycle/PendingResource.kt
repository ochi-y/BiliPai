package com.android.purebilibili.core.lifecycle

/** 导航暂存资源：接收方取走后接管释放；取消导航只释放尚未取走的资源。 */
internal class PendingResource<T : Any>(value: T, private val release: (T) -> Unit) {
    private var pending: T? = value

    val isAvailable: Boolean get() = pending != null

    /** 借用期间仍由入口负责释放，只有 take 才转移所有权。 */
    fun peek(): T? = pending

    fun take(): T? = pending.also { pending = null }

    fun dispose() {
        take()?.let(release)
    }
}
