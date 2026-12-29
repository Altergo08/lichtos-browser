# Браузер LichtOS

Браузер для телевизора и пульта, сделан на исходниках [TV Bro](https://github.com/truefedex/tv-bro) 3.2.0 для приставок с LichtOS (Android 10). Здесь лежат полные исходники. Готовая программа — в [выпусках LichtOS](https://github.com/Altergo08/lichtos-releases/releases).

Приложение не связано с автором TV Bro и не одобрено им. С вопросами об этой сборке к нему не обращайтесь.

## Что изменено
Изменения внесены в декабре 2026 года, все они видны в коммите поверх исходного. Главное:
- новый вид: вкладки сверху, своя стартовая страница, один экран для истории, закладок, загрузок и настроек;
- свой значок и имя;
- кнопка «Меню» на пульте открывает вкладки над сайтом;
- фильтр рекламы готов с первой секунды, а не после закачки списков;
- «Назад» возвращает страницу из памяти;
- главный экран приставки может разогреть браузер заранее;
- номер версии и ответ программе обновлений LichtOS.

Не взяты картинки и описания для магазинов и сборка на GitHub.

## Сборка
Нужны JDK 21 и Android SDK 37 (путь к нему — в `local.properties`, строка `sdk.dir=`).

```
./gradlew :app:assembleFossGeckoExcludedRelease -x lint
```

Готовый файл появится в `app/build/outputs`, он без подписи: подпишите его своим ключом через `apksigner`. Номер версии задаёт `-Pnumber=`.

Готовый фильтр рекламы в исходники не входит, без него браузер скачает списки сам при первом запуске. Собрать его: положить `easylist.txt`, `easyprivacy.txt` и `ruadlist.txt` в одну папку и запустить

```
./gradlew :adblock:testDebugUnitTest --tests '*ReadyEngineTest' --rerun -PadblockLists=/папка/списков -PadblockReady=/путь/к/app/src/main/assets/adblock-ready/engine.bin
```

## Лицензия
TV Bro — © 2019 Fedir Tsapana, условия в [LICENSE.md](LICENSE.md). Они действуют и на наши изменения. Изменённую программу нельзя называть «TV Bro», брать её значок и идентификатор, а в окне «О приложении» нужна ссылка на исходный проект.

В готовой программе внутри лежит фильтр, собранный из списков [EasyList и EasyPrivacy](https://easylist.to) (GPL 3 или CC BY-SA 3.0) и [RU AdList](https://github.com/easylist/ruadlist) (CC BY 3.0). Остальные части перечислены в `app/src/main/assets/notices`. Гарантий нет.

---

**In English.** A TV browser for LichtOS boxes, built on the sources of TV Bro 3.2.0 by Fedir Tsapana (https://github.com/truefedex/tv-bro) and changed in December 2026. Complete source code under the TV Bro license, see LICENSE.md. Not affiliated with or endorsed by the TV Bro author. No warranty.
