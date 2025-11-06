package com.example.coptimizer.database

import androidx.room.TypeConverter
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import com.example.coptimizer.automationdetector.DetectedAutomationType
import com.example.coptimizer.automationdetector.AutomationSource
import com.example.coptimizer.automationdetector.EvidenceType
import com.example.coptimizer.automationdetector.EventType
import com.example.coptimizer.AutomationType
import com.example.coptimizer.optimization.OptimizationType
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import com.example.coptimizer.rules.RuleTriggerType
import com.example.coptimizer.rules.RuleActionType

class Converters {
    private val formatter = DateTimeFormatter.ISO_LOCAL_DATE_TIME
    private val gson = Gson()
    
    @TypeConverter
    fun fromTimestamp(value: String?): LocalDateTime? {
        return value?.let { LocalDateTime.parse(it, formatter) }
    }
    
    @TypeConverter
    fun dateToTimestamp(date: LocalDateTime?): String? {
        return date?.format(formatter)
    }
    
    // DetectedAutomationType converters
    @TypeConverter
    fun fromDetectedAutomationType(type: DetectedAutomationType?): String? {
        return type?.name
    }
    
    @TypeConverter
    fun toDetectedAutomationType(type: String?): DetectedAutomationType? {
        return type?.let { DetectedAutomationType.valueOf(it) }
    }
    
    // AutomationSource converters
    @TypeConverter
    fun fromAutomationSource(source: AutomationSource?): String? {
        return source?.name
    }
    
    @TypeConverter
    fun toAutomationSource(source: String?): AutomationSource? {
        return source?.let { AutomationSource.valueOf(it) }
    }
    
    // EvidenceType converters
    @TypeConverter
    fun fromEvidenceType(type: EvidenceType?): String? {
        return type?.name
    }
    
    @TypeConverter
    fun toEvidenceType(type: String?): EvidenceType? {
        return type?.let { EvidenceType.valueOf(it) }
    }
    
    // EventType converters
    @TypeConverter
    fun fromEventType(type: EventType?): String? {
        return type?.name
    }
    
    @TypeConverter
    fun toEventType(type: String?): EventType? {
        return type?.let { EventType.valueOf(it) }
    }
    
    // AutomationType converters
    @TypeConverter
    fun fromAutomationType(type: AutomationType?): String? {
        return type?.name
    }
    
    @TypeConverter
    fun toAutomationType(type: String?): AutomationType? {
        return type?.let { AutomationType.valueOf(it) }
    }
    
    // OptimizationType converters
    @TypeConverter
    fun fromOptimizationType(type: OptimizationType?): String? {
        return type?.name
    }
    
    @TypeConverter
    fun toOptimizationType(type: String?): OptimizationType? {
        return type?.let { OptimizationType.valueOf(it) }
    }

    // RuleTriggerType converters
    @TypeConverter
    fun fromRuleTriggerType(type: RuleTriggerType?): String? {
        return type?.name
    }

    @TypeConverter
    fun toRuleTriggerType(type: String?): RuleTriggerType? {
        return type?.let { RuleTriggerType.valueOf(it) }
    }

    // RuleActionType converters
    @TypeConverter
    fun fromRuleActionType(type: RuleActionType?): String? {
        return type?.name
    }

    @TypeConverter
    fun toRuleActionType(type: String?): RuleActionType? {
        return type?.let { RuleActionType.valueOf(it) }
    }
    
    // Map<String, Long> converters for ML entities
    @TypeConverter
    fun fromStringLongMap(value: String?): Map<String, Long>? {
        if (value == null) return null
        val type = object : TypeToken<Map<String, Long>>() {}.type
        return gson.fromJson(value, type)
    }
    
    @TypeConverter
    fun toStringLongMap(map: Map<String, Long>?): String? {
        if (map == null) return null
        return gson.toJson(map)
    }
}
