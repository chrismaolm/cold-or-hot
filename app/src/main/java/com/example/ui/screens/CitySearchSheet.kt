package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.CityEntity
import com.example.model.CitySearchResult

@Composable
fun CitySearchScreen(
  query: String,
  results: List<CitySearchResult>,
  savedCities: List<CityEntity>,
  defaultCityCode: String?,
  cardColors: Pair<Color, Color> = Color(0xFF165CD6) to Color(0xFF438EFF),
  isSearching: Boolean,
  isLocating: Boolean,
  onQueryChange: (String) -> Unit,
  onLocateCurrentCity: () -> Unit,
  onAddCity: (CitySearchResult) -> Unit,
  onSelectSavedCity: (CityEntity) -> Unit,
  onSetDefaultCity: (CityEntity) -> Unit,
  onDeleteSavedCity: (String) -> Unit,
  onOpenWidgetPreview: () -> Unit,
  onBack: () -> Unit,
) {
  BackHandler(onBack = onBack)

  val opaqueTop = cardColors.first.copy(alpha = 1f)
  val opaqueBottom = cardColors.second.copy(alpha = 1f)
  val displayResults = if (query.isBlank()) results.take(4) else results

  Box(
    modifier =
      Modifier.fillMaxSize()
        .background(Color.Black.copy(alpha = 0.52f))
        .clickable(
          interactionSource = remember { MutableInteractionSource() },
          indication = null,
          onClick = onBack,
        )
        .statusBarsPadding()
        .navigationBarsPadding()
        .imePadding()
        .padding(horizontal = 18.dp, vertical = 20.dp),
    contentAlignment = Alignment.Center,
  ) {
    Box(
      modifier =
        Modifier.fillMaxWidth()
          .widthIn(max = 520.dp)
          .heightIn(max = 640.dp)
          .clip(RoundedCornerShape(28.dp))
          .background(Brush.verticalGradient(listOf(opaqueTop, opaqueBottom)))
          .border(
            width = 1.dp,
            color = Color.White.copy(alpha = 0.18f),
            shape = RoundedCornerShape(28.dp),
          )
          .clickable(
            interactionSource = remember { MutableInteractionSource() },
            indication = null,
            onClick = {},
          )
          .testTag("city_search_card"),
    ) {
      Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 18.dp)) {
        // Minimalist Header
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = "城市",
            fontSize = 22.sp,
            fontWeight = FontWeight.SemiBold,
            color = Color.White,
            modifier = Modifier.weight(1f),
          )
          Surface(
            onClick = onOpenWidgetPreview,
            shape = RoundedCornerShape(50),
            color = Color.White.copy(alpha = 0.16f),
            modifier =
              Modifier.minimumInteractiveComponentSize()
                .testTag("open_widget_from_city_sheet"),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Icon(
                imageVector = Icons.Rounded.Widgets,
                contentDescription = "桌面卡片",
                modifier = Modifier.size(16.dp),
                tint = Color.White,
              )
              Spacer(modifier = Modifier.width(6.dp))
              Text(
                text = "桌面卡片",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Medium,
                color = Color.White,
              )
            }
          }
          Spacer(modifier = Modifier.width(4.dp))
          IconButton(
            onClick = onBack,
            modifier = Modifier.testTag("city_search_back_button"),
          ) {
            Icon(
              imageVector = Icons.Rounded.Close,
              contentDescription = "关闭",
              tint = Color.White,
            )
          }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Minimalist Search Field with Locate Icon inside Right Slot
        TextField(
          value = query,
          onValueChange = onQueryChange,
          modifier =
            Modifier.fillMaxWidth()
              .clip(RoundedCornerShape(16.dp))
              .testTag("city_search_input"),
          placeholder = {
            Text(
              text = "搜索城市",
              color = Color.White.copy(alpha = 0.56f),
              fontSize = 15.sp,
            )
          },
          leadingIcon = {
            Icon(
              imageVector = Icons.Rounded.Search,
              contentDescription = null,
              tint = Color.White.copy(alpha = 0.78f),
            )
          },
          trailingIcon = {
            Row(verticalAlignment = Alignment.CenterVertically) {
              if (isSearching) {
                CircularProgressIndicator(
                  modifier = Modifier.size(16.dp),
                  strokeWidth = 2.dp,
                  color = Color.White,
                )
                Spacer(modifier = Modifier.width(4.dp))
              } else if (query.isNotEmpty()) {
                IconButton(onClick = { onQueryChange("") }) {
                  Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "清除搜索",
                    tint = Color.White.copy(alpha = 0.78f),
                  )
                }
              }
              IconButton(
                onClick = { if (!isLocating) onLocateCurrentCity() },
                modifier = Modifier.testTag("locate_current_city_button"),
              ) {
                if (isLocating) {
                  CircularProgressIndicator(
                    modifier = Modifier.size(18.dp),
                    strokeWidth = 2.dp,
                    color = Color.White,
                  )
                } else {
                  Icon(
                    imageVector = Icons.Rounded.MyLocation,
                    contentDescription = "定位当前位置",
                    tint = Color.White.copy(alpha = 0.90f),
                  )
                }
              }
            }
          },
          singleLine = true,
          shape = RoundedCornerShape(16.dp),
          colors =
            TextFieldDefaults.colors(
              focusedContainerColor = Color.White.copy(alpha = 0.16f),
              unfocusedContainerColor = Color.White.copy(alpha = 0.14f),
              focusedTextColor = Color.White,
              unfocusedTextColor = Color.White,
              cursorColor = Color.White,
              focusedIndicatorColor = Color.Transparent,
              unfocusedIndicatorColor = Color.Transparent,
              disabledIndicatorColor = Color.Transparent,
            ),
        )

        Spacer(modifier = Modifier.height(16.dp))

        LazyColumn(
          verticalArrangement = Arrangement.spacedBy(14.dp),
          modifier = Modifier.fillMaxWidth().weight(1f, fill = false),
        ) {
          if (savedCities.isNotEmpty() && query.isBlank()) {
            item {
              Column {
                Row(
                  modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Text(
                    text = "已添加 (${savedCities.size})",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Medium,
                    color = Color.White.copy(alpha = 0.74f),
                  )
                  Text(
                    text = "星标城市同步至桌面插件",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.52f),
                  )
                }

                // Single merged container for all saved cities
                Surface(
                  shape = RoundedCornerShape(18.dp),
                  color = Color.White.copy(alpha = 0.12f),
                  border = BorderStroke(0.5.dp, Color.White.copy(alpha = 0.16f)),
                  modifier = Modifier.fillMaxWidth().testTag("saved_cities_group"),
                ) {
                  Column(modifier = Modifier.fillMaxWidth()) {
                    savedCities.forEachIndexed { index, city ->
                      val isDefault = city.cityCode == defaultCityCode
                      Row(
                        modifier =
                          Modifier.fillMaxWidth()
                            .background(
                              if (city.isPrimary) Color.White.copy(alpha = 0.12f)
                              else Color.Transparent
                            )
                            .clickable {
                              onSelectSavedCity(city)
                              onBack()
                            }
                            .padding(horizontal = 14.dp, vertical = 10.dp)
                            .testTag("saved_city_row_${city.cityCode}"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                      ) {
                        Column(modifier = Modifier.weight(1f)) {
                          Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                              text = city.name,
                              fontSize = 17.sp,
                              fontWeight = FontWeight.SemiBold,
                              color = Color.White,
                              maxLines = 1,
                              overflow = TextOverflow.Ellipsis,
                            )
                            if (isDefault) {
                              Spacer(modifier = Modifier.width(8.dp))
                              Surface(
                                shape = RoundedCornerShape(50),
                                color = Color(0xFFFFD166).copy(alpha = 0.24f),
                              ) {
                                Text(
                                  text = "默认",
                                  style = MaterialTheme.typography.labelSmall,
                                  fontWeight = FontWeight.SemiBold,
                                  color = Color(0xFFFFE599),
                                  modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                )
                              }
                            }
                          }
                          if (city.isPrimary) {
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                              text = "当前查看中",
                              style = MaterialTheme.typography.labelSmall,
                              color = Color.White.copy(alpha = 0.72f),
                            )
                          }
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                          Surface(
                            onClick = { if (!isDefault) onSetDefaultCity(city) },
                            shape = RoundedCornerShape(50),
                            color = Color.White.copy(alpha = if (isDefault) 0.22f else 0.12f),
                            modifier =
                              Modifier.minimumInteractiveComponentSize()
                                .testTag("set_default_city_${city.cityCode}"),
                          ) {
                            Row(
                              modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                              verticalAlignment = Alignment.CenterVertically,
                            ) {
                              Icon(
                                imageVector =
                                  if (isDefault) Icons.Rounded.Star else Icons.Rounded.StarOutline,
                                contentDescription =
                                  if (isDefault) "${city.name}已是默认城市"
                                  else "将${city.name}设为默认城市",
                                tint =
                                  if (isDefault) Color(0xFFFFE082)
                                  else Color.White.copy(alpha = 0.78f),
                                modifier = Modifier.size(15.dp),
                              )
                              Spacer(modifier = Modifier.width(4.dp))
                              Text(
                                text = if (isDefault) "默认城市" else "设为默认",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Medium,
                                color =
                                  if (isDefault) Color(0xFFFFE599)
                                  else Color.White.copy(alpha = 0.84f),
                              )
                            }
                          }
                          if (savedCities.size > 1) {
                            IconButton(
                              onClick = { onDeleteSavedCity(city.cityCode) },
                              modifier = Modifier.testTag("delete_city_${city.cityCode}"),
                            ) {
                              Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = "删除 ${city.name}",
                                tint = Color.White.copy(alpha = 0.68f),
                              )
                            }
                          }
                        }
                      }
                      if (index < savedCities.lastIndex) {
                        HorizontalDivider(
                          modifier = Modifier.padding(horizontal = 14.dp),
                          thickness = 0.5.dp,
                          color = Color.White.copy(alpha = 0.12f),
                        )
                      }
                    }
                  }
                }
              }
            }
          }

          item {
            Column {
              Text(
                text = if (query.isBlank()) "热门城市" else "搜索结果",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Medium,
                color = Color.White.copy(alpha = 0.74f),
                modifier = Modifier.padding(bottom = 8.dp),
              )

              if (displayResults.isEmpty() && !isSearching) {
                Surface(
                  shape = RoundedCornerShape(18.dp),
                  color = Color.White.copy(alpha = 0.10f),
                  modifier = Modifier.fillMaxWidth(),
                ) {
                  Text(
                    text = "没有找到“$query”，请尝试输入其他城市名称",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.72f),
                    modifier = Modifier.padding(16.dp),
                  )
                }
              } else if (query.isBlank()) {
                // Single merged 2x2 block for top 4 popular cities
                Surface(
                  shape = RoundedCornerShape(18.dp),
                  color = Color.White.copy(alpha = 0.12f),
                  border = BorderStroke(0.5.dp, Color.White.copy(alpha = 0.16f)),
                  modifier = Modifier.fillMaxWidth().testTag("popular_cities_group"),
                ) {
                  val rows = displayResults.chunked(2)
                  Column(modifier = Modifier.fillMaxWidth().padding(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    rows.forEach { pair ->
                      Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                      ) {
                        pair.forEach { item ->
                          val alreadySaved = savedCities.any { it.cityCode == item.cityCode }
                          Surface(
                            onClick = { onAddCity(item) },
                            shape = RoundedCornerShape(13.dp),
                            color = Color.White.copy(alpha = if (alreadySaved) 0.14f else 0.08f),
                            modifier =
                              Modifier.weight(1f)
                                .minimumInteractiveComponentSize()
                                .testTag("search_result_${item.cityCode}"),
                          ) {
                            Row(
                              modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                              verticalAlignment = Alignment.CenterVertically,
                              horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                              Text(
                                text = item.name,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Medium,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                              )
                              Spacer(modifier = Modifier.width(6.dp))
                              Icon(
                                imageVector =
                                  if (alreadySaved) Icons.Rounded.Check else Icons.Rounded.Add,
                                contentDescription = if (alreadySaved) "切换" else "添加",
                                modifier = Modifier.size(16.dp),
                                tint =
                                  if (alreadySaved) Color.White.copy(alpha = 0.65f)
                                  else Color.White,
                              )
                            }
                          }
                        }
                        if (pair.size == 1) {
                          Spacer(modifier = Modifier.weight(1f))
                        }
                      }
                    }
                  }
                }
              } else {
                // Single merged container for search results
                Surface(
                  shape = RoundedCornerShape(18.dp),
                  color = Color.White.copy(alpha = 0.12f),
                  border = BorderStroke(0.5.dp, Color.White.copy(alpha = 0.16f)),
                  modifier = Modifier.fillMaxWidth().testTag("search_results_group"),
                ) {
                  Column(modifier = Modifier.fillMaxWidth()) {
                    displayResults.forEachIndexed { index, item ->
                      val alreadySaved = savedCities.any { it.cityCode == item.cityCode }
                      Row(
                        modifier =
                          Modifier.fillMaxWidth()
                            .clickable { onAddCity(item) }
                            .padding(horizontal = 14.dp, vertical = 12.dp)
                            .testTag("search_result_${item.cityCode}"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                      ) {
                        Text(
                          text = item.name,
                          fontSize = 16.sp,
                          fontWeight = FontWeight.Medium,
                          color = Color.White,
                          maxLines = 1,
                          overflow = TextOverflow.Ellipsis,
                          modifier = Modifier.weight(1f),
                        )
                        Surface(
                          shape = RoundedCornerShape(50),
                          color = Color.White.copy(alpha = if (alreadySaved) 0.12f else 0.24f),
                        ) {
                          Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                          ) {
                            Icon(
                              imageVector =
                                if (alreadySaved) Icons.Rounded.Check else Icons.Rounded.Add,
                              contentDescription = null,
                              modifier = Modifier.size(15.dp),
                              tint = Color.White,
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                              text = if (alreadySaved) "切换" else "添加",
                              style = MaterialTheme.typography.labelSmall,
                              color = Color.White,
                            )
                          }
                        }
                      }
                      if (index < displayResults.lastIndex) {
                        HorizontalDivider(
                          modifier = Modifier.padding(horizontal = 14.dp),
                          thickness = 0.5.dp,
                          color = Color.White.copy(alpha = 0.12f),
                        )
                      }
                    }
                  }
                }
              }
            }
          }
        }
      }
    }
  }
}
