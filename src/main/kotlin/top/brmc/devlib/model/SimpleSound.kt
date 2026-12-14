package top.brmc.devlib.model

import org.bukkit.Location
import org.bukkit.Sound
import org.bukkit.entity.Player
import top.brmc.devlib.MinecraftVersion
import top.brmc.devlib.Valid
import top.brmc.devlib.remain.CompSound

/**
 * 存放声音、音量和音调的类
 */
class SimpleSound {
    /**
     * Bukkit 声音值
     */
    
    private var sound: Sound?

    /**
     * 音量值
     */
    private var volume: Float = 1.0f

    /**
     * 音调值
     */
    private var pitch: Float = 1.0f

    /**
     * 音调是否随机？
     */
    private var randomPitch: Boolean = false

    /**
     * 此声音是否启用？
     */
    private var enabled: Boolean = true

    /**
     * 创建一个新声音
     *
     * @param sound
     * @param volume
     * @param pitch
     */
    constructor(sound: Sound, volume: Float, pitch: Float) : this(sound, volume, pitch, false, true)

    /**
     * 创建一个音调随机的新声音
     *
     * @param sound
     * @param volume
     */
    constructor(sound: Sound, volume: Float) : this(sound, volume, 1.0f, true, true)

    /**
     * 从原始行创建一个新声音，
     * 我们接受纯 SOUND 名称，或如下语法：SOUND VOLUME PITCH
     * 例如：ENTITY_PLAYER_HURT 1.0F 1.0F
     *
     * 设置为 'none' 表示禁用
     *
     * @param line
     */
    constructor(line: String) {
        if (line == null) {
            throw NullPointerException("line is marked non-null but is null")
        }
        if ("none".equals(line)) {
            this.sound = CompSound.UI_BUTTON_CLICK.getSound()
            this.volume = 0.0f
            this.enabled = false
            return
        }
        val values: Array<String> =
            (if (line.contains(", ")) line.split(", ") else line.split(" ")).toTypedArray()
        val compSound: CompSound? = CompSound.fromName(values[0])
        Valid.checkNotNull(
            compSound,
            "Sound \'" + values[0] + "\' does not exists (in your Minecraft version " + MinecraftVersion.getFullVersion() + ")! Pick one from mineacademy.org/sounds"
        )
        this.sound = compSound!!.getSound()
        if (values.size == 1) {
            this.volume = 1.0f
            this.pitch = 1.5f
            return
        }
        Valid.checkBoolean(
            values.size == 3,
            "Malformed sound type, use format: \'sound\' OR \'sound volume pitch\'. Got: " + line
        )
        Valid.checkNotNull(this.sound, "Unable to parse sound from: " + line)
        val volumeRaw: String = values[1]
        val pitchRaw: String = values[2]
        this.volume = volumeRaw.toFloat()
        if ("random".equals(pitchRaw)) {
            this.pitch = 1.0f
            this.randomPitch = true
        } else this.pitch = pitchRaw.toFloat()
    }

    /**
     * 向给定玩家播放该声音
     *
     * @param players
     */
    fun play(players: Iterable<Player>) {
        if (this.enabled) for (player in players) this.play(player)
    }

    /**
     * 向给定玩家播放该声音
     *
     * @param player
     */
    fun play(player: Player) {
        if (this.enabled) {
            Valid.checkNotNull(this.sound)
            try {
                player.playSound(player.getLocation(), this.sound!!, this.volume, this.getPitch())
            } catch (err: NoSuchMethodError) {
            }
        }
        // Legacy MC
    }

    /**
     * 在给定位置播放该声音
     *
     * @param location
     */
    fun play(location: Location) {
        if (this.enabled) {
            Valid.checkNotNull(this.sound)
            try {
                location.getWorld().playSound(location, this.sound!!, this.volume, this.getPitch())
            } catch (err: NoSuchMethodError) {
            }
        }
        // Legacy MC
    }

    /**
     * 若 [isRandomPitch] 为 true 则返回随机音调，否则返回音调
     *
     * @return
     */
    fun getPitch(): Float {
        return if (this.randomPitch) Math.random().toFloat() else this.pitch
    }

    /**
     * 返回序列化后的声音，不支持随机音调
     */
    override fun toString(): String {
        return if (this.enabled) this.sound.toString() + " " + this.volume + " " + (if (this.randomPitch) "random" else this.pitch) else "none"
    }

    /**
     * Bukkit 声音值
     */
    
    fun getSound(): Sound? {
        return this.sound
    }

    /**
     * 音量值
     */
    fun getVolume(): Float {
        return this.volume
    }

    /**
     * 音调是否随机？
     */
    fun isRandomPitch(): Boolean {
        return this.randomPitch
    }

    /**
     * 此声音是否启用？
     */
    fun isEnabled(): Boolean {
        return this.enabled
    }

    private constructor(
        sound: Sound,
        volume: Float,
        pitch: Float,
        randomPitch: Boolean,
        enabled: Boolean
    ) {
        if (sound == null) {
            throw NullPointerException("sound is marked non-null but is null")
        }
        this.sound = sound
        this.volume = volume
        this.pitch = pitch
        this.randomPitch = randomPitch
        this.enabled = enabled
    }
}
