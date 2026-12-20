package cz.nalada.app

import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputConnection
import androidx.compose.runtime.Composable
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.platform.InterceptPlatformTextInput
import androidx.compose.ui.platform.PlatformTextInputMethodRequest

/**
 * Text fields inside [content] ask the keyboard not to learn from what is typed (T34, R7): no personalised
 * suggestions built from notes, and nothing for keyboards that sync their word lists. Used for the note, the savour
 * line and the companion's name. It is a request (IME_FLAG_NO_PERSONALIZED_LEARNING); keyboards that respect it
 * (Gboard, SwiftKey, Samsung) treat the field like an incognito tab.
 *
 * InterceptPlatformTextInput is still experimental in Compose; delegation (`by request`) keeps this working if the
 * request interface gains members.
 */
@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun NoKeyboardLearning(content: @Composable () -> Unit) {
    InterceptPlatformTextInput(
        interceptor = { request, nextHandler ->
            val private = object : PlatformTextInputMethodRequest by request {
                override fun createInputConnection(outAttributes: EditorInfo): InputConnection {
                    val connection = request.createInputConnection(outAttributes)
                    outAttributes.imeOptions = withNoPersonalizedLearning(outAttributes.imeOptions)
                    return connection
                }
            }
            nextHandler.startInputMethod(private)
        },
        content = content,
    )
}

/** Adds the flag without touching the action (Done, Next) Compose already set. */
internal fun withNoPersonalizedLearning(imeOptions: Int): Int = imeOptions or EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING
