package com.example.ninja

import com.intellij.openapi.actionSystem.AnAction
import com.intellij.openapi.actionSystem.AnActionEvent
import com.intellij.openapi.ui.Messages

class NinjaAction : AnAction() {
    override fun actionPerformed(e: AnActionEvent) {
        Messages.showMessageDialog(
            e.project,
            "Hello from Ninja Plugin! This works in both IntelliJ IDEA and Android Studio.",
            "Ninja Plugin",
            Messages.getInformationIcon()
        )
    }
}