package com.example.firebaseapp

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.example.firebaseapp.ui.theme.FirebaseAppTheme
import kotlinx.serialization.Serializable
import com.google.firebase.firestore.ServerTimestamp
import java.util.Date
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.toObjects
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import android.widget.Toast
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.google.firebase.firestore.firestore
import com.google.firebase.Firebase

data class UserData(
    val imie: String = "",
    val nazwisko: String = "",
    val wiek: Int = 0
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {

            MainScreen()
        }
    }
}


val db = Firebase.firestore
const val COLLECTION_NAME = "users"



@Composable
fun MainScreen() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {

        Card(modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp)) {
            SendUserDataSection(modifier = Modifier.padding(16.dp))
        }


        Card(modifier = Modifier.fillMaxWidth()) {
            RetrieveUserDataSection(modifier = Modifier.padding(16.dp))
        }
    }
}



@Composable
fun SendUserDataSection(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    var imie by remember { mutableStateOf("") }
    var nazwisko by remember { mutableStateOf("") }
    var wiekText by remember { mutableStateOf("") }

    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text("Wprowadź Dane", style = MaterialTheme.typography.headlineMedium)
        Spacer(Modifier.height(8.dp))

        OutlinedTextField(
            value = imie,
            onValueChange = { imie = it },
            label = { Text("Imię") },
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = nazwisko,
            onValueChange = { nazwisko = it },
            label = { Text("Nazwisko") },
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = wiekText,
            onValueChange = { wiekText = it.filter { char -> char.isDigit() } },
            label = { Text("Wiek") },
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(16.dp))

        Button(
            onClick = {
                val wiek = wiekText.toIntOrNull()
                if (imie.isNotBlank() && nazwisko.isNotBlank() && wiek != null && wiek > 0) {
                    val userData = UserData(imie, nazwisko, wiek)
                    sendDataToFirestore(db, userData,
                        onSuccess = {
                            Toast.makeText(context, "Dane wysłane pomyślnie!", Toast.LENGTH_SHORT).show()
                            imie = ""
                            nazwisko = ""
                            wiekText = ""
                        },
                        onFailure = { e ->
                            Toast.makeText(context, "Błąd: ${e.message}", Toast.LENGTH_LONG).show()
                        }
                    )
                } else {
                    Toast.makeText(context, "Wypełnij poprawnie wszystkie pola.", Toast.LENGTH_SHORT).show()
                }
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Wyślij")
        }
    }
}


fun sendDataToFirestore(
    db: FirebaseFirestore,
    userData: UserData,
    onSuccess: () -> Unit,
    onFailure: (Exception) -> Unit
) {
    db.collection(COLLECTION_NAME)
        .add(userData)
        .addOnSuccessListener {
            onSuccess()
        }
        .addOnFailureListener { e ->
            onFailure(e)
        }
}


@Composable
fun RetrieveUserDataSection(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    var users by remember { mutableStateOf(emptyList<UserData>()) }
    var isLoading by remember { mutableStateOf(false) }

    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text("Pobrane Dane", style = MaterialTheme.typography.headlineMedium)
        Spacer(Modifier.height(8.dp))

        Button(
            onClick = {
                isLoading = true
                retrieveDataFromFirestore(db,
                    onSuccess = { dataList ->
                        users = dataList
                        isLoading = false
                        Toast.makeText(context, "Pobrano ${dataList.size} użytkowników.", Toast.LENGTH_SHORT).show()
                    },
                    onFailure = { e ->
                        isLoading = false
                        Toast.makeText(context, "Błąd: ${e.message}", Toast.LENGTH_LONG).show()
                    }
                )
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(if (isLoading) "Ładowanie..." else "Pobierz")
        }
        Spacer(Modifier.height(16.dp))


        if (users.isNotEmpty()) {
            LazyColumn(modifier = Modifier.fillMaxWidth().heightIn(max = 300.dp)) {
                items(users) { user ->
                    UserDataItem(user = user)
                    Divider()
                }
            }
        } else if (!isLoading) {
            Text("Brak danych do wyświetlenia. Kliknij 'Pobierz'.")
        }
    }
}


@Composable
fun UserDataItem(user: UserData) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column {
            Text("Imię i Nazwisko:", style = MaterialTheme.typography.labelMedium)
            Text("${user.imie} ${user.nazwisko}", style = MaterialTheme.typography.bodyLarge)
        }
        Text("Wiek: ${user.wiek}", style = MaterialTheme.typography.titleMedium)
    }
}


fun retrieveDataFromFirestore(
    db: FirebaseFirestore,
    onSuccess: (List<UserData>) -> Unit,
    onFailure: (Exception) -> Unit
) {
    db.collection(COLLECTION_NAME)
        .get()
        .addOnSuccessListener { result ->
            val userList = result.documents.mapNotNull { document ->
                document.toObject(UserData::class.java)
            }
            onSuccess(userList)
        }
        .addOnFailureListener { exception ->
            onFailure(exception)
        }
}