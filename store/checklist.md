# Чек-лист публикации Neon Dodge 2.3.2 в RuStore

## 1. Готово в репозитории

- [x] APK 2.3.2 собран, `versionCode = 25`, `versionName = 2.3.2`
- [x] Подпись релиза настроена для v1 + v2 + v3
- [x] Иконка 512×512 (`store/icon-512.png`)
- [x] Четыре актуальные промо-карточки 1080×1920 (`store/screenshots/`)
- [x] Описание карточки обновлено под 2.3.2 (`store/listing-ru.md`)
- [x] Политика конфиденциальности (`store/privacy-policy-ru.md`)
- [x] В карточках нет упоминаний удалённого «Испытания дня», Hardcore x5 или отсутствия рекламы
- [x] В Git версионируются Markdown-тексты и скриншоты карточки
- [ ] Релизный APK скопирован в `dist/NeonDodge-2.3.2.apk`

## 2. Перед отправкой в RuStore

- [ ] Указать контактный e-mail в `listing-ru.md` и `privacy-policy-ru.md`
- [ ] Опубликовать политику конфиденциальности по публичному URL
- [x] Проверить установку debug APK на эмуляторе Android API 36
- [ ] Проверить установку release APK на реальном устройстве или эмуляторе
- [ ] Сделать резервную копию `keystore/release.jks` и паролей
- [ ] Проверить, что в консоли RuStore выбран тот же package name и ключ подписи

## 3. Загрузка карточки

1. Загрузить `dist/NeonDodge-2.3.2.apk`.
2. Заполнить название, краткое и полное описание из `listing-ru.md`.
3. Загрузить `store/icon-512.png`.
4. Загрузить 4 промо-карточки из `store/screenshots/`.
5. Указать категорию «Игры → Аркады», возрастной рейтинг 6+ и теги из карточки.
6. В декларации безопасности указать: используется Yandex Mobile Ads SDK; нужны INTERNET, ACCESS_NETWORK_STATE и VIBRATE; игровой прогресс хранится локально.
7. Отправить приложение на модерацию.

## 4. Проверка APK

```powershell
& "$env:LOCALAPPDATA\Android\Sdk\build-tools\36.1.0\apksigner.bat" `
  verify --min-sdk-version 26 --verbose dist\NeonDodge-2.3.2.apk

& "$env:LOCALAPPDATA\Android\Sdk\build-tools\36.1.0\aapt2.exe" `
  dump badging dist\NeonDodge-2.3.2.apk | Select-Object -First 1
```

Ожидается: `package name='com.isaev.neondodge' versionCode='25' versionName='2.3.2'`.
