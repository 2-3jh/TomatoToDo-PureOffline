package com.offline.tomatotodo.pure.domain.model

data class FocusRecord(
    val id: Long = 0L,
    val todoId: Long,
    val todoNameSnapshot: String,
    val durationMinutes: Int,
    val startedAtMillis: Long,
    val endedAtMillis: Long,
    val epochDay: Long,
    val abandoned: Boolean = false,
    val abandonReason: String = "",
    val note: String = ""
)

enum class FocusSessionState { IDLE, RUNNING, PAUSED, RESTING }

enum class ClockStyle(val id: Int, val displayName: String) {
    STANDARD_RING(0, "普通圆环"),
    DIGITAL_LED(1, "电子时钟"),
    FLIP_CLOCK(2, "翻页时钟"),
    DOODLE(3, "涂鸦风"),
    MINIMAL_DIAL(4, "极简表盘"),
    MATRIX_RAIN(5, "字符雨"),
    FIREWORK_PARTICLES(6, "绚丽烟花"),
    JELLY_BUBBLES(7, "果冻气泡"),
    FLOW_POSTER(8, "流光海报"),
    MINIMAL_DOTS(9, "极简圆点"),
    ANALOG_CLOCK(10, "拟真时钟")
}

enum class ClockFontPreset(val displayName: String) {
    DEFAULT("系统默认"),
    MONOSPACE("等宽数字"),
    SERIF("经典衬线"),
    SANS_SERIF("现代无衬线"),
    CURSIVE("手写艺术")
}

enum class AmbientWallpaper(val displayName: String, val isDynamic: Boolean) {
    AI_AURORA_CABIN("极光雪屋", false),
    AI_LOFI_STUDY("雨夜书房", false),
    AI_ZEN_BAMBOO("晨雾竹林", false),
    AI_TWILIGHT_OCEAN("暮色灯塔", false),
    SEASON_SPRING("春日樱林", false),
    SEASON_SUMMER("盛夏海风", false),
    SEASON_AUTUMN("秋枫晚照", false),
    SEASON_WINTER("冬雪静谧", false),
    ANIME_NIGHT("漫画星空", false),
    MINIMAL_ART("极简留白", false),
    FLOW_AURORA("极光流光", true),
    COSMOS_STARFIELD("深空星云", true),
    GINKGO_SKY("暖阳秋叶", true),
    CARD_1("晨曦云海", false),
    CARD_2("静谧山湖", false),
    CARD_3("暮色森林", false),
    CARD_4("星空剪影", false),
    CARD_5("海风微澜", false),
    CARD_6("暮色山岚", false),
    CARD_7("林间雾霭", false),
    SEASON_1("季卡·初晴", false),
    SEASON_2("季卡·夏夜", false),
    SEASON_3("季卡·秋枫", false),
    SEASON_4("季卡·雪霁", false),
    SEASON_5("季卡·星河", false)
}

enum class AudioCategory(val title: String) {
    NATURE("自然音"),
    AMBIENT("氛围音乐"),
    LIGHT("轻音乐")
}

data class AudioTrack(
    val id: String,
    val title: String,
    val category: AudioCategory,
    val rawResName: String
)

data class MixerChannel(
    val track: AudioTrack,
    val volume: Float = 0.7f
)

data class ActiveSession(
    val todoId: TodoId,
    val todoName: String,
    val timingMode: TimingMode,
    val state: FocusSessionState,
    val startedAtMillis: Long,
    val baseElapsedMillis: Long,
    val targetEndElapsedMillis: Long,
    val pausedRemainingOrElapsedMillis: Long,
    val totalDurationMillis: Long,
    val remainingQueueIds: List<Long> = emptyList()
)

data class TimerUiSnapshot(
    val state: FocusSessionState = FocusSessionState.IDLE,
    val todoId: TodoId? = null,
    val todoName: String = "",
    val timingMode: TimingMode = TimingMode.Countdown(25),
    val displayMillis: Long = 0L,
    val totalMillis: Long = 1L,
    val progress: Float = 1f,
    val remainingQueueCount: Int = 0
)
