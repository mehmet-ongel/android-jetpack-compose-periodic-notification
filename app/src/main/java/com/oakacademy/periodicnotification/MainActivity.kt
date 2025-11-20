package com.oakacademy.periodicnotification

import android.Manifest
import android.annotation.SuppressLint
import android.app.Activity
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.oakacademy.periodicnotification.ui.theme.PeriodicNotificationTheme
import java.util.Calendar

private const val CHANNEL_ID = "counter_notification_channel"
private const val NOTIFICATION_ID = 1

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            PeriodicNotificationTheme {
                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    MainScreen(
                        innerPadding = innerPadding,
                        context = this
                    )
                }
            }
        }
    }
}

@Composable
fun MainScreen(
    innerPadding: PaddingValues,
    context: Activity
) {

    var showTimePickerDialog by remember { mutableStateOf(false) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->

        if (isGranted){
            //start notification
            //startNotification(context = context)
            hasExactAlarm(
                context = context,
                onExactAlarmGranted = {showTimePickerDialog = true}
            )
        }

    }

    LaunchedEffect(Unit) {
        createChannel(context = context)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(innerPadding),
        contentAlignment = Alignment.Center
    ){

        Button(
            onClick = {

                hasPermission(
                    context = context,
                    permissionLauncher = permissionLauncher
                ){
                    showTimePickerDialog = true
                }

            }
        ) {
            Text("Set Notification Time")
        }

    }

    if (showTimePickerDialog){
        CustomTimePickerDialog(
            context = context
        ) {
            showTimePickerDialog = false
        }
    }


}

private fun hasPermission(
    context: Activity,
    permissionLauncher : ActivityResultLauncher<String>,
    onExactAlarmGranted: () -> Unit
){

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU){

        if (ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS)
            == PackageManager.PERMISSION_GRANTED){

            //start notification
            //startNotification(context = context)
            hasExactAlarm(
                context = context,
                onExactAlarmGranted = onExactAlarmGranted
            )


        }else{
            permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }

    }else{
        //start notification
        //startNotification(context = context)
        hasExactAlarm(
            context = context,
            onExactAlarmGranted = onExactAlarmGranted
        )
    }

}

private fun createChannel(context: Activity){

    //Notification Channel for Android Oreo (API 26-Android 8.0) and above
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O){
        val channel = NotificationChannel(CHANNEL_ID,"Counter Notification", NotificationManager.IMPORTANCE_HIGH)
        val manager : NotificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.createNotificationChannel(channel)
    }

}

private fun hasExactAlarm(
    context: Activity,
    onExactAlarmGranted:()-> Unit
){

    val alarmManager : AlarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

    val isExactAlarmGranted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S){
        alarmManager.canScheduleExactAlarms()
    }else{
        true
    }

    if (isExactAlarmGranted){
        onExactAlarmGranted()
    }else{
        val intent = Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM)
        context.startActivity(intent)
    }

}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomTimePickerDialog(
    context: Activity,
    onDismiss:()-> Unit
){
    val calendar = Calendar.getInstance()

    val currentHour = calendar.get(Calendar.HOUR_OF_DAY)
    val currentMinute = calendar.get(Calendar.MINUTE)

    val timePickerState = rememberTimePickerState(
        initialHour = currentHour,
        initialMinute = currentMinute,
        is24Hour = false
    )

    AlertDialog(
        onDismissRequest = {onDismiss()},
        title = {Text("Choose a Time")},
        text = { TimePicker(state = timePickerState) },
        confirmButton = {

            Button(
                onClick = {
                    calendar.apply {
                        set(Calendar.HOUR_OF_DAY,timePickerState.hour)
                        set(Calendar.MINUTE,timePickerState.minute)
                        set(Calendar.SECOND,0)
                        set(Calendar.MILLISECOND,0)
                    }

                    val intent = Intent(context, NotificationReceiver::class.java)

                    //Pending Intent
                    val pendingIntent = PendingIntent.getBroadcast(
                        context,
                        100,
                        intent,
                        PendingIntent.FLAG_IMMUTABLE
                    )

                    //AlarmManager
                    val alarmManager : AlarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
                    alarmManager.setExact(
                        AlarmManager.RTC_WAKEUP,
                        calendar.timeInMillis,
                        pendingIntent
                    )

                    Toast.makeText(context,"Alarm set.", Toast.LENGTH_SHORT).show()

                    onDismiss()

                }
            ) { Text("Set")}

        },
        dismissButton = {
            Button(onClick = {onDismiss()}) { Text("Cancel") }
        }
    )





}















