package com.fambokki.lemiespese

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.Checkroom
import androidx.compose.material.icons.rounded.DirectionsBus
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LocalGasStation
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.ShoppingCart
import androidx.compose.material.icons.rounded.TheaterComedy
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector

data class Categoria(val nome: String, val breve: String, val icona: ImageVector, val colore: Color)

val CATEGORIE = listOf(
    Categoria("Spesa alimentare", "Spesa", Icons.Rounded.ShoppingCart, Color(0xFF2E7D32)),
    Categoria("Casa", "Casa", Icons.Rounded.Home, Color(0xFF1565C0)),
    Categoria("Bollette", "Bollette", Icons.Rounded.Bolt, Color(0xFFE09500)),
    Categoria("Trasporti", "Trasporti", Icons.Rounded.DirectionsBus, Color(0xFF00838F)),
    Categoria("Carburante", "Carburante", Icons.Rounded.LocalGasStation, Color(0xFFC62828)),
    Categoria("Salute", "Salute", Icons.Rounded.Favorite, Color(0xFFAD1457)),
    Categoria("Ristoranti", "Ristoranti", Icons.Rounded.Restaurant, Color(0xFFE65100)),
    Categoria("Svago", "Svago", Icons.Rounded.TheaterComedy, Color(0xFF6A1B9A)),
    Categoria("Abbigliamento", "Vestiti", Icons.Rounded.Checkroom, Color(0xFF00695C)),
    Categoria("Regali", "Regali", Icons.Rounded.CardGiftcard, Color(0xFFD81B60)),
    Categoria("Altro", "Altro", Icons.Rounded.MoreHoriz, Color(0xFF546E7A)),
)

fun categoria(nome: String): Categoria = CATEGORIE.firstOrNull { it.nome == nome } ?: CATEGORIE.last()
