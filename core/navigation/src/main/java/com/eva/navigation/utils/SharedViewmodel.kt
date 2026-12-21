package com.eva.navigation.utils

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavController
import com.eva.designsystem.viewmodel.AppViewModel

@Composable
inline fun <reified T : AppViewModel> NavBackStackEntry.sharedViewmodel(controller: NavController): T {

    val parent = this.destination.parent?.route ?: return hiltViewModel<T>()

    val parentBackstack = remember(this) {
        controller.getBackStackEntry(parent)
    }

    return hiltViewModel<T>(viewModelStoreOwner = parentBackstack)
}

@Composable
inline fun <reified VM : AppViewModel, reified VMF> NavBackStackEntry.sharedViewmodel(
    controller: NavController,
    noinline factory: (VMF) -> VM,
): VM {

    val parent = this.destination.parent?.route ?: return hiltViewModel<VM>()

    val parentBackstack = remember(this) {
        controller.getBackStackEntry(parent)
    }

    return hiltViewModel<VM, VMF>(viewModelStoreOwner = parentBackstack, creationCallback = factory)
}
