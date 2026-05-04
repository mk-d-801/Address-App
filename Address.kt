package enikki

import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.Button
import androidx.compose.material.MaterialTheme
import androidx.compose.material.Text
import androidx.compose.material.TextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toComposeImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.WindowState
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberDialogState
import com.fasterxml.jackson.databind.JsonNode
import com.fasterxml.jackson.module.kotlin.jacksonObjectMapper
import enikki.commons.EnikkiRecord
import enikki.commons.dl_object_detection
import enikki.commons.getFileFromResource
import enikki.commons.get_weather_data
import enikki.commons.http_get
import org.jetbrains.skia.Image
import java.awt.FileDialog
import java.io.File

private fun parse_json(json_txt: String): MutableMap<String, String> {
    val mapper = jacksonObjectMapper()
    val root: JsonNode = mapper.readTree(json_txt)
    val address1 = root.get("results").get(0).get("address1").asText()
    val address2 = root.get("results").get(0).get("address2").asText()
    val address3 = root.get("results").get(0).get("address3").asText()

    var addressMap: MutableMap<String, String> = mutableMapOf(
        "address1" to address1,
        "address2" to address2,
        "address3" to address3)
    return addressMap
}



@Composable
private fun SaveScreen() {
    var postCode by remember { mutableStateOf("") }
    var prefecture by remember { mutableStateOf("") }
    var city by remember { mutableStateOf("") }
    var town by remember { mutableStateOf("") }
    var address by remember { mutableStateOf("") }
    val url = "https://zipcloud.ibsnet.co.jp/api/search?zipcode="

    var state_is_openErrorDialog by remember { mutableStateOf(false) }    // メッセージダイアログ
    var state_is_openSuccessDialog by remember { mutableStateOf(false) }
    var isSaveButtonEnabled by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier.fillMaxSize().padding(5.dp),
    ) {

        Row(
            modifier = Modifier.padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "郵便番号",
                modifier = Modifier.weight(1f)
            )
            TextField(
                value = postCode,
                onValueChange = { postCode = it},
                modifier = Modifier.weight(2f),
                singleLine = true,
                maxLines = 1,
            )
            Button(
                modifier = Modifier.fillMaxWidth().padding(10.dp,5.dp,0.dp,5.dp).weight(1f),
                onClick = {
                    println("btn clicked")
                    val thread = Thread() {
                        runCatching {
                            val json_txt = http_get(url+postCode)
                            val all_address = parse_json(json_txt)
                            prefecture = all_address["address1"].toString()
                            city = all_address["address2"].toString()
                            town = all_address["address3"].toString()
                        }.onSuccess {
                            println("Success!:$it")
                            isSaveButtonEnabled = true
                        }.onFailure {
                            println("Error!:$it")
                            isSaveButtonEnabled = false
                            state_is_openErrorDialog = true
                        }
                    }.start()
                }
            ) {
                Text(text = "取得")
            }
        }

        Row(
            modifier = Modifier.padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "都道府県",
                modifier = Modifier.weight(1f)
            )
            TextField(
                value = prefecture,
                onValueChange = {prefecture = it},
                modifier = Modifier.weight(3f),
                singleLine = true,
                maxLines = 1,
            )
        }

        Row(
            modifier = Modifier.padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "市町村区",
                modifier = Modifier.weight(1f)
            )
            TextField(
                value = city,
                onValueChange = {city = it },
                modifier = Modifier.weight(3f),
                singleLine = true,
                maxLines = 1,
            )
        }

        Row(
            modifier = Modifier.padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "町域名",
                modifier = Modifier.weight(1f)
            )
            TextField(
                value = town,
                onValueChange = {town = it},
                modifier = Modifier.weight(3f),
                singleLine = true,
                maxLines = 1,
            )
        }

        Row(
            modifier = Modifier.padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "その他番地",
                modifier = Modifier.weight(1f)
            )
            TextField(
                value = address,
                onValueChange = {address = it},
                modifier = Modifier.weight(3f).height(80.dp),
                singleLine = false,
                maxLines = 3
            )
        }

        Button(
            modifier = Modifier.fillMaxWidth().padding(10.dp),
            enabled = isSaveButtonEnabled,
            onClick = {
                if (postCode.isBlank() || prefecture.isBlank() || city.isBlank() || town.isBlank()){
                    state_is_openErrorDialog = true
                } else {
                    val filename: String = "data/zipcode.csv"
                    val file: File = File(filename)
                    try {
                        val newData = "$postCode,$prefecture,$city,$town,$address\n"
                        file.appendText(newData)
                        println("btn clicked, save data")
                        state_is_openSuccessDialog = true
                    } catch (e: Exception) {
                        println("Error!:$e")
                        state_is_openErrorDialog = true
                    }
                }
            }
        ) {
        Text(text = "保存")
        }

        if (state_is_openSuccessDialog) {
            MessageDialog("データを正常に保存しました。") {
                state_is_openSuccessDialog = false
            }
        }

        if (state_is_openErrorDialog) {
            MessageDialog("入力にエラーがあります。") {
                state_is_openErrorDialog = false
            }
        }
    }
}

@Composable
private fun MessageDialog(msg: String, onClick: () -> Unit = {}) {
    Dialog(
        title = "メッセージ",
        state = rememberDialogState(width = 200.dp, height = 200.dp),
        onCloseRequest = onClick,
    ) {
        Column(modifier = Modifier.fillMaxSize().padding(10.dp)) {
            Text(msg, modifier = Modifier.weight(1f))
            Button(
                onClick = onClick
            ) {
                Text(text = "閉じる")
            }
        }
    }
}

fun main() = application {
    Window(
        onCloseRequest = ::exitApplication,
        state = WindowState(width = 400.dp, height = 700.dp)
    ) {
        MaterialTheme {
            SaveScreen()
        }
    }
}