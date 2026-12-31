package com.lucianbc.receiptscan.v2.ui.screens

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.MaterialTheme
import androidx.compose.material.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.lucianbc.receiptscan.v2.R
import com.lucianbc.receiptscan.v2.domain.Category
import com.lucianbc.receiptscan.v2.ui.components.NavigationBarParams
import com.lucianbc.receiptscan.v2.ui.components.Screen
import com.lucianbc.receiptscan.v2.ui.components.TitleBar
import com.lucianbc.receiptscan.v2.ui.viewModels.CategoriesViewModel


@ExperimentalFoundationApi
@Composable
fun CategoriesScreen(params: NavigationBarParams, viewModel: CategoriesViewModel) {
    val categories by viewModel.categories.collectAsState()

    Screen {
        TitleBar(title = "Categories", backEnabled = true, params = params)
        LazyVerticalGrid(
            columns = GridCells.Fixed(2)
        ) {
            items(categories) {
                CategoryItem(it) {
                    viewModel.setCategory(it)
                    params.goBack()
                }
            }
        }
    }
}


@Composable
fun CategoryItem(category: Category, onClick: OnClick) {
    Column(
        modifier = Modifier
            .clickable { onClick?.invoke() }
            .padding(vertical = 16.dp, horizontal = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        CategoryAvatar(category = category)
        Spacer(modifier = Modifier.height(8.dp))
        Text(text = category.let {
            when (it) {
                Category.NotAssigned -> "Others"
                else -> it.name
            }
        })
    }
}

@Composable
fun CategoryAvatar(category: Category, size: Int = 80, padding: Int = 16) {
    Image(
        contentDescription = "",
        modifier = Modifier
            .background(MaterialTheme.colors.secondary, shape = CircleShape)
            .padding(padding.dp)
            .width(size.dp)
            .height(size.dp),
        painter = painterResource(id = category.icon()),
    )
}

fun Category.icon(): Int {
    return when (this) {
        Category.NotAssigned -> R.drawable.ic_coin_24dp
        Category.Grocery -> R.drawable.ic_grocery
        Category.Coffee -> R.drawable.ic_coffee_cup
        Category.Transportation -> R.drawable.ic_taxi
        Category.Restaurant -> R.drawable.ic_restaurant
        Category.Snack -> R.drawable.ic_snack
    }
}

@ExperimentalFoundationApi
@Preview
@Composable
fun CategoriesScreenPreview() {
    CategoriesScreen(NavigationBarParams.Empty, CategoriesViewModel.Empty)
}
