package com.hourlyfitness.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hourlyfitness.app.model.CustomExercise
import com.hourlyfitness.app.model.ExerciseCatalog
import com.hourlyfitness.app.ui.theme.BrandSurface
import com.hourlyfitness.app.ui.theme.BrandTextSecondary
import com.hourlyfitness.app.ui.theme.exerciseColor

@Composable
fun CustomExercisesDialog(
    customExercises: List<CustomExercise>,
    onAdd: (name: String, unitLabel: String, colorKey: String) -> Unit,
    onDelete: (id: String) -> Unit,
    onDismiss: () -> Unit
) {
    var name by remember { mutableStateOf("") }
    var unit by remember { mutableStateOf("reps") }
    var colorKey by remember { mutableStateOf("teal") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = BrandSurface,
        title = { Text("Custom Exercises", color = Color.White, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Exercise name (e.g. Pull-ups, Plank)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = unit == "reps",
                        onClick = { unit = "reps" },
                        label = { Text("Reps") }
                    )
                    FilterChip(
                        selected = unit == "sec",
                        onClick = { unit = "sec" },
                        label = { Text("Seconds") }
                    )
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    ExerciseCatalog.availableColorKeys.forEach { key ->
                        val c = exerciseColor(key)
                        Box(
                            modifier = Modifier
                                .size(26.dp)
                                .clip(CircleShape)
                                .background(c)
                                .border(
                                    width = if (colorKey == key) 2.5.dp else 0.dp,
                                    color = if (colorKey == key) Color.White else Color.Transparent,
                                    shape = CircleShape
                                )
                                .clickable { colorKey = key }
                        )
                    }
                }

                Button(
                    onClick = {
                        if (name.trim().isNotEmpty()) {
                            onAdd(name.trim(), unit, colorKey)
                            name = ""
                        }
                    },
                    enabled = name.trim().isNotEmpty(),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Add Exercise")
                }

                if (customExercises.isNotEmpty()) {
                    HorizontalDivider(color = Color.White.copy(alpha = 0.1f))
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        customExercises.forEach { item ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(10.dp)
                                            .clip(CircleShape)
                                            .background(exerciseColor(item.colorKey))
                                    )
                                    Text(
                                        text = "${item.name} (${item.unitLabel})",
                                        color = Color.White,
                                        fontSize = 14.sp
                                    )
                                }
                                IconButton(onClick = { onDelete(item.id) }) {
                                    Icon(
                                        Icons.Rounded.Delete,
                                        contentDescription = "Remove",
                                        tint = BrandTextSecondary
                                    )
                                }
                            }
                        }
                    }
                } else {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        "No custom exercises yet. Add Pull-ups, Lunges, or timed Planks above.",
                        fontSize = 12.sp,
                        color = BrandTextSecondary
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Done")
            }
        }
    )
}
