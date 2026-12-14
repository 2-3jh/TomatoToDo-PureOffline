package com.offline.tomatotodo.pure.infrastructure.audio

import com.offline.tomatotodo.pure.R
import com.offline.tomatotodo.pure.domain.model.AudioCategory
import com.offline.tomatotodo.pure.domain.model.AudioTrack

/**
 * Built-in offline white noise and chime catalog backed strictly by local res/raw assets.
 */
object BuiltInAudioCatalog {

    val tracks: List<AudioTrack> = listOf(
        // 自然音 (Nature)
        AudioTrack("bonfire", "篝火噼啪", AudioCategory.NATURE, "bonfire_pure"),
        AudioTrack("wind_leaf", "林间风叶", AudioCategory.NATURE, "wind_leaf"),
        AudioTrack("ticking", "经典钟摆", AudioCategory.NATURE, "ticking"),
        AudioTrack("ticking3", "轻柔滴答", AudioCategory.NATURE, "ticking3"),
        AudioTrack("ticking_new", "机械秒针", AudioCategory.NATURE, "ticking_new"),

        // 氛围音乐 (Ambient)
        AudioTrack("huanmeng", "幻梦时光", AudioCategory.AMBIENT, "skin_huanmeng_music"),
        AudioTrack("leyuan", "乐园午后", AudioCategory.AMBIENT, "skin_leyuan_music"),
        AudioTrack("shizhu", "拾光筑梦", AudioCategory.AMBIENT, "skin_shizhu_music"),
        AudioTrack("xuejing", "雪境静谧", AudioCategory.AMBIENT, "skin_xuejing_music"),

        // 轻音乐 (Light)
        AudioTrack("piano", "静谧钢琴", AudioCategory.LIGHT, "piano"),
        AudioTrack("music_box", "八音盒", AudioCategory.LIGHT, "music_box"),
        AudioTrack("kanoon", "空灵卡农", AudioCategory.LIGHT, "kanoon"),
        AudioTrack("muyu", "静心木鱼", AudioCategory.LIGHT, "muyu"),
    )

    fun resolveRawResId(rawResName: String): Int? = when (rawResName) {
        "bonfire_pure" -> R.raw.bonfire_pure
        "wind_leaf" -> R.raw.wind_leaf
        "ticking" -> R.raw.ticking
        "ticking3" -> R.raw.ticking3
        "ticking_new" -> R.raw.ticking_new
        "skin_huanmeng_music" -> R.raw.skin_huanmeng_music
        "skin_leyuan_music" -> R.raw.skin_leyuan_music
        "skin_shizhu_music" -> R.raw.skin_shizhu_music
        "skin_xuejing_music" -> R.raw.skin_xuejing_music
        "piano" -> R.raw.piano
        "music_box" -> R.raw.music_box
        "kanoon" -> R.raw.kanoon
        "muyu" -> R.raw.muyu
        "ring_complete" -> R.raw.ring_complete
        "ding" -> R.raw.ding
        "clear" -> R.raw.clear
        "class_ring_1" -> R.raw.class_ring_1
        "class_ring_2" -> R.raw.class_ring_2
        else -> null
    }
}
