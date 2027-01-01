package com.cosmibit.profitness.core.ui

/** Kategori -> yedek fotoğraf URL'i (eskiden WorkoutViewModel.categoryImageFallback; URL'ler aynı). */
fun categoryImageUrl(category: String): String = when {
    category.contains("Göğüs", ignoreCase = true) ->
        "https://images.unsplash.com/photo-1571019614242-c5c5dee9f50b?w=800"
    category.contains("Sırt", ignoreCase = true) ->
        "https://images.unsplash.com/photo-1605296867304-46d5465a13f1?w=800"
    category.contains("Omuz", ignoreCase = true) ->
        "https://images.unsplash.com/photo-1581009146145-b5ef050c2e1e?w=800"
    category.contains("Bacak", ignoreCase = true) ||
    category.contains("Quad", ignoreCase = true) ->
        "https://images.unsplash.com/photo-1567013127542-490d757e51fc?w=800"
    category.contains("Core", ignoreCase = true) ->
        "https://images.unsplash.com/photo-1599058917212-d750089bc07e?w=800"
    category.contains("Kardiyo", ignoreCase = true) ->
        "https://images.unsplash.com/photo-1571019613454-1cb2f99b2d8b?w=800"
    else ->
        "https://images.unsplash.com/photo-1534438327276-14e5300c3a48?w=800"
}

private const val HareketKlasoru = "file:///android_asset/hareket/"

/** Görseli uygulamayla gelen hareketler (katalog id'sinin ilk 8 hanesi; dosyalar assets/hareket). */
private val HareketGorselleri = setOf(
    "09da1663", "4d0727c7", "0497b03b",
    "9e64d1e6", "57818e32", "58b7f2ed", "61d6d425", "c6045d1d",
    "fcf7cb10", "c0917820", "1f049b2f", "7d77c47a", "2d32d9d9",
    "328f7e14", "beac9ceb", "de06dd06", "3033ee9b", "eae7c21b",
)

/** Hareketin aşamalı (başlangıç/orta/bitiş) görseli; yoksa boş. */
fun hareketGorseli(exerciseId: String): String =
    exerciseId.take(8).takeIf { it in HareketGorselleri }?.let { "$HareketKlasoru$it.webp" }.orEmpty()

fun hareketGorseliMi(url: String): Boolean = url.startsWith(HareketKlasoru)

/** Arka plan ve küçük resim için tek aşamalı kare; diğer adresler aynen döner. */
fun kareGorsel(url: String): String =
    if (hareketGorseliMi(url)) url.removeSuffix(".webp") + "-tek.webp" else url
