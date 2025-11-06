package com.example.coptimizer.rules

import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.TypeConverters
import com.example.coptimizer.database.Converters
import java.time.LocalDateTime

@Entity(tableName = "user_rules")
@TypeConverters(Converters::class)
data class UserRule(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    val name: String,
    val enabled: Boolean = true,
    val triggerType: RuleTriggerType,
    val triggerParamsJson: String, // JSON for trigger parameters
    val actionType: RuleActionType,
    val actionParamsJson: String, // JSON for action parameters
    val createdAt: LocalDateTime = LocalDateTime.now(),
    val updatedAt: LocalDateTime = LocalDateTime.now()
)

enum class RuleTriggerType {
    TIME_WINDOW,          // startHour:Int, endHour:Int (0-23)
    BATTERY_BELOW,        // threshold:Int (0-100)
    WIFI_CONNECTED,       // connected:Boolean
    SCREEN_OFF,           // none
    CHARGING_STATE        // isCharging:Boolean
}

enum class RuleActionType {
    SET_BRIGHTNESS,       // targetPercent:Int (0-100)
    TOGGLE_WIFI,          // enable:Boolean
    ENABLE_DND,           // none (recommendation only if restricted)
    SET_TIMEOUT_SECONDS,  // seconds:Int
    ENABLE_BATTERY_SAVER  // none (recommendation on most devices)
}


