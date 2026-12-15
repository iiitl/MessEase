package com.theayushyadav11.MessEase.utils

import androidx.annotation.IdRes
import androidx.fragment.app.Fragment
import androidx.navigation.NavController
import androidx.navigation.fragment.findNavController

/**
 * Follows [actionId] only when it starts from the current destination, and says whether it did.
 *
 * NavController.navigate throws IllegalArgumentException for an action the current destination
 * does not have. That happens when a Firebase result or a second tap arrives after the user has
 * already moved to another screen.
 */
fun NavController.navigateIfCurrent(@IdRes actionId: Int): Boolean {
    if (currentDestination?.getAction(actionId) == null) return false
    navigate(actionId)
    return true
}

/** [NavController.navigateIfCurrent] for a fragment, doing nothing once it is detached. */
fun Fragment.navigateIfCurrent(@IdRes actionId: Int): Boolean =
    isAdded && findNavController().navigateIfCurrent(actionId)
