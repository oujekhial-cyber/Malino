package ir.kharjyar.app.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import ir.kharjyar.app.weather.IranianCity
import ir.kharjyar.app.weather.IranianProvince
import ir.kharjyar.app.weather.placeStartsWith

@Composable
fun WeatherLocationPicker(
    provinces: List<IranianProvince>,
    selectedProvince: IranianProvince?,
    selectedCity: IranianCity?,
    onProvinceSelected: (IranianProvince) -> Unit,
    onCitySelected: (IranianCity) -> Unit,
    enabled: Boolean = true
) {
    SearchablePlaceSelector("استان", selectedProvince?.name, provinces.map { it.name }, enabled) { name ->
        provinces.firstOrNull { it.name == name }?.let(onProvinceSelected)
    }
    SearchablePlaceSelector("شهر", selectedCity?.name, selectedProvince?.cities.orEmpty().map { it.name }, enabled && selectedProvince != null) { name ->
        selectedProvince?.cities?.firstOrNull { it.name == name }?.let(onCitySelected)
    }
    if (selectedProvince == null) Text("ابتدا استان را انتخاب کنید.", style = MaterialTheme.typography.bodySmall)
}

/** Search is a filter, not a free-text selection; only an explicit list item is accepted. */
@Composable
private fun SearchablePlaceSelector(label: String, selected: String?, options: List<String>, enabled: Boolean, onSelect: (String) -> Unit) {
    var open by remember { mutableStateOf(false) }
    var query by remember { mutableStateOf("") }
    val matches = remember(query, options) { options.filter { placeStartsWith(it, query) } }
    OutlinedButton(
        onClick = { query = ""; open = true }, enabled = enabled,
        modifier = Modifier.fillMaxWidth().testTag("weather-picker-$label")
    ) {
        Text("$label: ${selected ?: "انتخاب کنید"}", modifier = Modifier.weight(1f))
        Icon(Icons.Filled.ArrowDropDown, contentDescription = null)
    }
    if (open) AlertDialog(
        onDismissRequest = { open = false },
        title = { Text("انتخاب $label") },
        text = {
            Column {
                OutlinedTextField(query, { query = it }, label = { Text("جست‌وجوی $label") },
                    singleLine = true, modifier = Modifier.fillMaxWidth().testTag("weather-search-$label"))
                Spacer(Modifier.height(8.dp))
                if (matches.isEmpty()) Text("موردی با این حروف پیدا نشد.", style = MaterialTheme.typography.bodySmall)
                else LazyColumn(Modifier.heightIn(max = 300.dp)) {
                    items(matches) { item ->
                        Text(item, modifier = Modifier.fillMaxWidth().clickable { onSelect(item); open = false }.padding(vertical = 12.dp, horizontal = 8.dp))
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = { open = false }) { Text("بستن") } }
    )
}
