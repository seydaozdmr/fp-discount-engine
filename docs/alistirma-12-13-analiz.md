# Alıştırma 12 ve 13 — Analiz: Result zinciri ve Validation ile hata biriktirme

İlgili kod:
- `src/main/java/com/example/exercises/QuantityParser.java` (12 — Güvenli sayı okuma)
- `src/main/java/com/example/exercises/MemberRegistration.java` (13 — Kayıt formu doğrulama)
- `src/main/java/com/example/fpcore/Result.java`, `Validation.java`

İki alıştırma aynı fikrin iki katmanıdır: 12 **tek bir alanı** doğrular, 13 aynı tekniği **birden çok alana**
uygulayıp hataları toplar.

## 1. Büyük resim

```
Alıştırma 12 (tek alan)                 Alıştırma 13 (form)
───────────────────────                 ─────────────────────────────────────────
parseQuantity(raw)                      register(email, password, age)
  notBlank ─flatMap─ toInt ─flatMap─      ├ validateEmail    → Result<String>  ─┐
  positive                                ├ validatePassword → Result<String>  ─┼ fromResult → map3 → Validation<Member>
  → Result<Integer>                       └ validateAge      → Result<Integer> ─┘
                                            (alıştırma 12'deki zincirin aynısı)
```

| | Alan **içinde** | Alanlar **arasında** |
|---|---|---|
| Tip | `Result<T>` | `Validation<T>` |
| Birleştirme | `flatMap` (sıralı) | `map3` (bağımsız) |
| İlk hatada | **durur** | **devam eder, toplar** |
| Neden | `"abc"` için "18'den küçük mü" sormak anlamsız | e-posta bozuksa şifre yine de kontrol edilmeli |

> **Kural:** adımlar birbirinin **sonucuna bağlıysa** `flatMap` (parse etmeden 18'i kontrol edemezsin).
> Adımlar **bağımsızsa** `map2`/`map3` ile hata biriktir (şifre kontrolü e-postaya bağlı değil).

## 2. Kullanılan parçalar

### 2.1 `Result<T>` — üç durumlu kutu

| Alt tip | Anlamı | `map` / `flatMap` |
|---|---|---|
| `Success(value)` | değer var | fonksiyonu çalıştırır |
| `Failure(exception)` | hata var, mesajı taşır | fonksiyonu **çağırmaz**, hatayı aynen iletir |
| `Empty` | değer yok, hata da yok | fonksiyonu çağırmaz, `Empty` döner |

Kısa devre, `Failure.flatMap`'in `f`'ye hiç dokunmamasından gelir:

```java
// Failure
public <U> Result<U> flatMap(Function<T, Result<U>> f) { return failure(exception); }
```

### 2.2 `map` ve `flatMap` farkı

| Fonksiyon şunu döndürüyorsa | Kullan | Örnek |
|---|---|---|
| düz değer (`A → B`), başarısız olamaz | `map` | `String::trim` |
| `Result<B>` (`A → Result<B>`), başarısız olabilir | `flatMap` | `toInt`, `parseAge`, `positive` |

`map` değeri kutudan **çıkarmaz**; kutunun içinde dönüştürür. `A → Result<B>` fonksiyonuna `map`
verilirse sonuç `Result<Result<B>>` olur ve iç hata dışarıdan `Success` gibi görünür.

```
" 3 " → notBlank → Success("3") → flatMap(toInt) → Success(3) → flatMap(positive) → Success(3)
"üç"  → notBlank → Success("üç") → flatMap(toInt) → Failure(adet sayı olmalı: üç) → (positive çalışmaz)
```

### 2.3 `Success.map` / `Success.flatMap` exception yakalar

```java
public <U> Result<U> map(Function<T, U> f) {
    try {
        U next = f.apply(value);
        return next == null ? Result.empty() : success(next);   // null → Empty
    } catch (RuntimeException e) {
        return failure(e);                                       // exception → Failure
    }
}
```

- Zincir zaten exception güvenlidir. `parseAge` içinde try/catch olmasaydı `flatMap` yine `Failure`
  üretirdi, ama mesaj Java'nınki olurdu (`For input string: "abc"`). Try/catch **mesajı kontrol etmek**
  için gereklidir: `yaş sayı olmalı: abc`.
- `map` içinde `null` dönen fonksiyon sonucu `Failure` değil `Empty` yapar (bkz. 3.2).

### 2.4 Fabrika metotları

| Metot | Ne yapar | Nerede |
|---|---|---|
| `Result.success(v)` | `Success`; `v` null ise NPE (`requireNonNull`) | 12 |
| `Result.failure(msg)` | `Failure(new IllegalStateException(msg))` | 12, 13 |
| `Result.of(v, msg)` | `v` null ise `Failure(msg)` | 13: ilk adım (null kontrolü) |
| `Result.of(pred, v, msg)` | koşul tutmazsa `Failure(String.format(msg, v))`; koşul exception fırlatırsa da `Failure` | 13: e-posta biçimi, şifre, yaş sınırı |
| `result.filter(pred, msg)` | `flatMap(v -> pred ? this : failure(msg))` | 13: boş metin |

Aynı iş iki stille yapıldı:

```java
// 12 — ternary
raw == null || raw.isBlank() ? Result.failure("adet boş olamaz") : Result.success(raw.trim())

// 13 — fpcore parçalarıyla
Result.of(raw, "yaş boş olamaz").map(String::trim).filter(t -> !t.isEmpty(), "yaş boş olamaz")
```

### 2.5 `Validation<T>` — hata biriktiren kutu

İki durumludur: değer ya da hata **listesi** (`List<String>`).

| Parça | Görevi |
|---|---|
| `fromResult(result)` | `Success` → `valid`, `Failure` → tek hatalı `invalid`, `Empty` → `"Empty value"` |
| `fromResult(result, emptyMessage)` | `Empty` için mesajı verir; `Failure`'ın mesajını **değiştirmez** |
| `map3(va, vb, vc, f)` | üçüne de bakar, hataları alan sırasıyla toplar; hata yoksa `f`'yi çağırır |
| `Member::new` | `Functions.TriFunction<String, String, Integer, Member>` olarak verilir |

`map3` `flatMap` kullanmaz; düz `if`'lerle üç alanı bağımsız kontrol eder. Değerler yalnızca hepsi geçerliyse
açılır, bu yüzden yarım bir `Member` oluşamaz.

## 3. Dikkat edilecek noktalar

### 3.1 `String.format` ve `%`
`Result.of(pred, v, msg)` mesajı `String.format(msg, v)` ile kurar.
- Kullanıcı değeri argüman olduğu için içinde `%` olması sorun değildir.
- Mesaj metninde `%` varsa (`"indirim %10'dan fazla olamaz"`) format patlar; `Result.of` bunu yakalayıp
  `"Exception while evaluating predicate"` döndürür, asıl mesaj kaybolur. `%%` kullanılmalı.

### 3.2 `Empty` ve `isEmpty()`
- `Failure`, `Empty`'den türer; `failure.isEmpty()` de **true** döner. Kontrolde `isFailure()` / `isSuccess()` kullan.
- Bir doğrulayıcı yanlışlıkla `Empty` üretirse `fromResult(result)` bunu `"Empty value"` yapar; hangi alanın boş
  olduğu kaybolur. `fromResult(result, "yaş boş olamaz")` gibi alan adlı sürüm tercih edilmeli.

### 3.3 Hassas veri
Şifre mesajında `%s` yoktur; `passwordIsNotLeakedInErrorMessage` testi bunu korur. `Result.of(pred, v, msg)`
koşul exception fırlattığında da mesajı `String.format(message, value)` ile kurar; mesajda `%s` olsaydı
şifre orada da sızabilirdi.

### 3.4 Yardımcı ile tam doğrulayıcıyı karıştırma
Aynı alan için hem yardımcı (`parseAge`: yalnız sayıya çevirir) hem tam doğrulayıcı (`validateAge`: boş +
sayı + 18 sınırı) vardır. `register` gibi dışa açık akış **tam doğrulayıcıyı** çağırmalıdır. Alıştırma
sırasında `register` önce `parseAge`'i çağırıyordu: `"15"` geçiyor, `null` için `yaş sayı olmalı: null`
dönüyordu; testler (`ageUnderMinimum`, `allThreeFieldsInvalidInFieldOrder`) yakaladı.

### 3.5 Sınır değerleri
"En az" kuralları `>=` ile yazılır: tam 8 karakterlik şifre ve 18 yaş geçerlidir
(`passwordExactlyMinimumLengthIsValid`, `ageExactlyMinimumIsValid`). Alıştırmada şifre önce `>` ile yazılmıştı.

### 3.6 Kod tekrarı
| İş | 12 | 13 |
|---|---|---|
| boş kontrolü + trim | `notBlank` | `validateEmail` / `validateAge` ilk üç satırı |
| int'e çevirme | `toInt` | `parseAge` |

Yalnız alan adı farklı. Alan adını parametre alan ortak yardımcılar çıkarılabilir:

```java
static Result<String>  notBlank(String raw, String field)   // "<field> boş olamaz"
static Result<Integer> toInt(String text, String field)     // "<field> sayı olmalı: <text>"
```

### 3.7 Hatalar düz metin
`Validation` hataları `List<String>` tutar. Formda hatayı ilgili alanın altında göstermek için alan bilgisi
gerekir; o zaman hata tipi `record FieldError(String field, String message)` olurdu.

## 4. Tasarım özeti

```
Sınır (dış dünya)          İçerisi (saf)                     Çıkış
─────────────────          ──────────────                    ─────
String (null olabilir) ──► Result zinciri (alan başına)  ──► Validation (form başına)
exception fırlatan API     map / flatMap / filter            map3 → valid(Member) | invalid([...])
  (Integer.parseInt)       try/catch tek yerde                değer yalnızca burada açılıyor
```

1. `null` ve exception sınırda bir kez yakalanır (`Result.of(raw, …)`, `toInt`, `parseAge`).
2. Her doğrulayıcı total fonksiyondur: hiçbir girdide exception fırlatmaz (`totalFunctionNeverThrows`, `neverThrows`).
3. Kutudan çıkış tek yerde yapılır: `map3` değerleri yalnızca hepsi geçerliyse açar.
4. Alan içinde sıralı (`flatMap`), alanlar arasında bağımsız (`map3`) — seçimi adımların birbirine bağlı olup olmadığı belirler.
