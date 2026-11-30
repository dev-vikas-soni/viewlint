package com.viewlint.gradle

import org.gradle.api.Action
import org.gradle.api.model.ObjectFactory
import org.gradle.api.provider.MapProperty
import org.gradle.api.provider.Property
import org.gradle.api.provider.SetProperty
import javax.inject.Inject

open class RuleConfigSpec {
    var disabled: Boolean = false
    val options: MutableMap<String, String> = mutableMapOf()

    fun option(key: String, value: String) {
        options[key] = value
    }
}

open class CustomRulesExtension @Inject constructor(objects: ObjectFactory) {
    val enabled: Property<Boolean> = objects.property(Boolean::class.java).convention(true)
    val disabledRules: SetProperty<String> = objects.setProperty(String::class.java).convention(emptySet())

    @Suppress("UNCHECKED_CAST")
    val ruleOptions: MapProperty<String, Map<String, String>> = objects.mapProperty(
        String::class.java,
        Map::class.java as Class<Map<String, String>>
    ).convention(emptyMap())

    fun rules(action: Action<CustomRulesExtension>) {
        action.execute(this)
    }

    fun disable(vararg ruleIds: String) {
        disabledRules.addAll(ruleIds.toList())
    }

    fun configure(ruleId: String, action: Action<RuleConfigSpec>) {
        val spec = RuleConfigSpec()
        action.execute(spec)
        val currentOptions = ruleOptions.getOrElse(emptyMap())[ruleId] ?: emptyMap()
        ruleOptions.put(ruleId, currentOptions + spec.options)
        if (spec.disabled) {
            disabledRules.add(ruleId)
        }
    }
}
