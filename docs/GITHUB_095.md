# Интеграция · 0.9.5
Git Credential Manager и REST API GitHub. GitHub App недоступно.
- [#23](https://github.com/davitayvazyan2807/CHRONICLES-The-Forgotten-Kingdom/pull/23) из feature/090-seal-vault после #19 и #21. [CI](https://github.com/davitayvazyan2807/CHRONICLES-The-Forgotten-Kingdom/actions/runs/49893797423), merge d1f68a8.
- [#24](https://github.com/davitayvazyan2807/CHRONICLES-The-Forgotten-Kingdom/pull/24) из feature/090-velena-council после #20 и #22. [CI](https://github.com/davitayvazyan2807/CHRONICLES-The-Forgotten-Kingdom/actions/runs/49893950045), merge ef2213c.
- После #24 git diff --exit-code origin/dev origin/test вернул 0. Совпали файлы дерева 70f42c0. main a21cc6c не изменялась. #6 открыт. В CI проверяются Village и SSE, игровые проверки выполняются отдельно.

## Изменения оформления

- feature/095-gothic-shell · [test #25](https://github.com/davitayvazyan2807/CHRONICLES-The-Forgotten-Kingdom/pull/25) → [dev #26](https://github.com/davitayvazyan2807/CHRONICLES-The-Forgotten-Kingdom/pull/26) · [CI](https://github.com/davitayvazyan2807/CHRONICLES-The-Forgotten-Kingdom/actions/runs/49896400780/job/153770797181) · результат a4e3d34aab
- feature/095-gothic-pages · [test #27](https://github.com/davitayvazyan2807/CHRONICLES-The-Forgotten-Kingdom/pull/27) → [dev #29](https://github.com/davitayvazyan2807/CHRONICLES-The-Forgotten-Kingdom/pull/29) · [CI](https://github.com/davitayvazyan2807/CHRONICLES-The-Forgotten-Kingdom/actions/runs/49898209182/job/153777438483) · результат 625c02d521
- feature/095-sound · [test #28](https://github.com/davitayvazyan2807/CHRONICLES-The-Forgotten-Kingdom/pull/28) → [dev #31](https://github.com/davitayvazyan2807/CHRONICLES-The-Forgotten-Kingdom/pull/31) · [CI](https://github.com/davitayvazyan2807/CHRONICLES-The-Forgotten-Kingdom/actions/runs/49898732020/job/153779326504) · результат 13de44df61
- feature/095-insets · [test #30](https://github.com/davitayvazyan2807/CHRONICLES-The-Forgotten-Kingdom/pull/30) → [dev #32](https://github.com/davitayvazyan2807/CHRONICLES-The-Forgotten-Kingdom/pull/32) · [CI](https://github.com/davitayvazyan2807/CHRONICLES-The-Forgotten-Kingdom/actions/runs/49974790277/job/154041459994) · результат cac95cdbd2

Рабочие ветки интегрированы отдельно. Перед каждым слиянием проверялись SHA головы и базы. Автоматический workflow Village и SSE запускается для PR в dev и после обновления dev. На test проверяли состав файлов, сборку Java и запуск клиента. Внешние JAR, профили игроков, логи, модели и игровые архивы не загружались в репозиторий. Открытый вопрос [#6](https://github.com/davitayvazyan2807/CHRONICLES-The-Forgotten-Kingdom/issues/6) сохранён.
