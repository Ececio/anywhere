package com.absinthe.anywhere_.utils

import com.absinthe.anywhere_.constants.AnywhereType
import com.absinthe.anywhere_.model.ExtraBean
import com.absinthe.anywhere_.model.TYPE_BOOLEAN
import com.absinthe.anywhere_.model.TYPE_INT
import com.absinthe.anywhere_.model.TYPE_STRING
import com.absinthe.anywhere_.model.ThirdAppShortcut
import com.absinthe.anywhere_.model.database.AnywhereEntity
import com.google.gson.Gson

/**
 * Builds an editable [AnywhereEntity] from a shortcut published by another app.
 *
 * The card uses the activity editor fields: [AnywhereEntity.param1] is the target package,
 * [AnywhereEntity.param2] the target class and [AnywhereEntity.param3] the serialized [ExtraBean].
 * The shortcut dump only prints extra values as text, so types are inferred the same way
 * [ThirdAppShortcut.toIntent] does it: booleans and integers keep their type, everything else is a
 * string.
 *
 * Shortcut intents are implicit unless the publisher named a component. An implicit intent keeps
 * its package and action here and is resolved again by the system on every launch: pinning the
 * activity that happens to resolve today breaks as soon as that activity is internal, protected by
 * a signature permission or simply does not declare the shortcut action in its filters.
 */
object ThirdAppShortcutConverter {

  fun toEntity(shortcut: ThirdAppShortcut): AnywhereEntity {
    val componentPackage = shortcut.component
      ?.substringBefore('/')
      ?.takeIf { it.isNotBlank() }
    val componentClass = shortcut.component
      ?.substringAfter('/', "")
      ?.takeIf { it.isNotBlank() }

    return toEntity(
      name = shortcut.label.ifBlank { shortcut.appLabel },
      appLabel = shortcut.appLabel,
      packageName = componentPackage
        ?: shortcut.targetPackage?.takeIf { it.isNotBlank() }
        ?: shortcut.packageName,
      className = componentClass,
      action = shortcut.action.orEmpty(),
      data = shortcut.data.orEmpty(),
      type = shortcut.mimeType.orEmpty(),
      extras = shortcut.extras.map { (key, value) -> inferredExtra(key, value) }
    )
  }

  fun toEntity(
    name: String,
    appLabel: String,
    packageName: String,
    className: String?,
    action: String,
    data: String,
    type: String,
    extras: List<ExtraBean.ExtraItem>
  ): AnywhereEntity {
    return AnywhereEntity(
      appName = name.ifBlank { appLabel.ifBlank { packageName } },
      param1 = packageName,
      param2 = className.orEmpty(),
      param3 = Gson().toJson(ExtraBean(action = action, data = data, type = type, extras = extras)),
      type = AnywhereType.Card.ACTIVITY,
      category = ""
    )
  }

  private fun inferredExtra(key: String, value: String): ExtraBean.ExtraItem = when {
    value == "true" || value == "false" -> ExtraBean.ExtraItem(TYPE_BOOLEAN, key, value)
    value.toIntOrNull() != null -> ExtraBean.ExtraItem(TYPE_INT, key, value)
    else -> ExtraBean.ExtraItem(TYPE_STRING, key, value)
  }
}
