package ru.mesh.foss.core

/** Application copy in Russian, English, Hungarian, Spanish and French. */
internal enum class Words(
    private val ru: String,
    private val en: String,
    private val hu: String,
    private val es: String,
    private val fr: String
) {
    ExpressivePalette("Сирень · системная", "Lilac · system", "Orgona · rendszer", "Lila · sistema", "Lilas · système"),
    AboutApp("О приложении", "About the app", "Az alkalmazásról", "Acerca de la aplicación", "À propos de l’application"),
    AppBuild("Версия %1\$s · Сборка %2\$d", "Version %1\$s · Build %2\$d", "Verzió %1\$s · Build %2\$d", "Versión %1\$s · Compilación %2\$d", "Version %1\$s · Build %2\$d"),
    ChangeColors("Сменить цвета", "Change colors", "Színek váltása", "Cambiar colores", "Changer les couleurs"),
    ExpressiveCredit("Часть функций перенесена из МЭШ Expressive · ametistik1337",
        "Includes features adapted from MESH Expressive · ametistik1337",
        "Egyes funkciók a MESH Expressive alkalmazásból származnak · ametistik1337",
        "Incluye funciones adaptadas de MESH Expressive · ametistik1337",
        "Certaines fonctions proviennent de MESH Expressive · ametistik1337"),
    NavigateBack("Назад", "Back", "Vissza", "Atrás", "Retour"),
    DiaryWelcome("Дневник МЭШ", "MESH diary", "MESH napló", "Diario MESH", "Carnet MESH"),
    DiaryGreeting("Привет, %s!", "Hello, %s!", "Szia, %s!", "¡Hola, %s!", "Bonjour, %s !"),
    DiaryWelcomeHint("Расписание, оценки и подарки в одном дневнике.", "Your schedule, grades and gifts in one diary.", "Órarend, jegyek és ajándékok egy naplóban.", "Tu horario, notas y regalos en un diario.", "Emploi du temps, notes et cadeaux dans un même carnet."),
    DiaryGifts("Подарки", "Gifts", "Ajándékok", "Regalos", "Cadeaux"),
    Dashboard("Дневник", "Diary", "Napló", "Diario", "Carnet"),
    Offline("Офлайн", "Offline", "Offline", "Sin conexión", "Hors ligne"),
    MarkAlerts("Уведомления об оценках", "Grade notifications", "Értesítések a jegyekről", "Avisos de calificaciones", "Notifications de notes"),
    NewMarks("Изменения в оценках: %d", "Grade changes: %d", "Jegyváltozások: %d", "Cambios en calificaciones: %d", "Notes modifiées : %d"),
    AllItems("Все", "All", "Mind", "Todos", "Tout"),
    UnfinishedTasks("Невыполненные", "Unfinished", "Befejezetlen", "Pendientes", "À faire"),
    WithDigitalTask("С ЦДЗ", "Digital tasks", "Digitális feladatok", "Tareas digitales", "Devoirs numériques"),
    HideFinished("Скрыть выполненные", "Hide completed", "Kész feladatok elrejtése", "Ocultar completadas", "Masquer les devoirs terminés"),
    CurrentTerm("Текущий период", "Current period", "Aktuális időszak", "Período actual", "Période actuelle"),
    SchoolPeriods("Периоды школы", "School periods", "Iskolai időszakok", "Períodos del centro", "Périodes de l’école"),
    Semesters("Полугодия", "Semesters", "Félévek", "Semestres", "Semestres"),
    Quarters("Четверти", "Quarters", "Negyedévek", "Cuartos", "Périodes de neuf semaines"),
    Trimesters("Триместры", "Trimesters", "Trimeszterek", "Trimestres", "Trimestres"),
    StudyModules("Модули", "Modules", "Modulok", "Módulos", "Modules"),
    GradeSimulator("Симулятор оценок", "Grade simulator", "Jegyszimulátor", "Simulador de notas", "Simulateur de notes"),
    SimulatedGrade("Пробная оценка", "Trial grade", "Próbajegy", "Nota simulada", "Note simulée"),
    AddSimulatedGrade("Добавить пробную оценку", "Add trial grade", "Próbajegy hozzáadása", "Añadir nota simulada", "Ajouter une note simulée"),
    UseWeights("Учитывать веса", "Use grade weights", "Súlyozott jegyek", "Usar ponderación", "Pondérer les notes"),
    DefaultThresholds("Стандартные пороги", "Default thresholds", "Alapértelmezett küszöbök", "Umbrales predeterminados", "Seuils par défaut"),
    CustomThresholds("Мои пороги", "Custom thresholds", "Egyedi küszöbök", "Mis umbrales", "Seuils personnels"),
    SchoolThresholds("Пороги школы", "School thresholds", "Iskolai küszöbök", "Umbrales del centro", "Seuils de l’école"),
    PeriodGrade("Прогноз за период", "Projected period grade", "Időszakos jegy becslése", "Nota prevista del período", "Note prévue pour la période"),
    GradesToReach("Оценок «%d» до цели: %s", "Grades of %d needed: %s", "Szükséges %d-es jegyek: %s", "Notas de %d necesarias: %s", "Notes de %d nécessaires : %s"),
    GradesInReserve("Допустимо оценок «%d»: %s", "Grades of %d within target: %s", "Célon belüli %d-esek: %s", "Notas de %d admisibles: %s", "Notes de %d admissibles : %s"),
    Attested("Аттестация", "Attestation", "Minősítés", "Calificación oficial", "Évaluation officielle"),
    ToCorrect("К исправлению", "To correct", "Javítandó", "Por corregir", "À corriger"),
    NoPoints("Нет оценок к исправлению", "No grades to correct", "Nincs javítandó jegy", "No hay notas para corregir", "Aucune note à corriger"),
    PhotoFromGallery("Из галереи", "From gallery", "Galériából", "Desde la galería", "Depuis la galerie"),
    PhotoUploadError("Не удалось прикрепить фото. Можно повторить.", "Could not attach the photo. Try again.", "A fénykép csatolása sikertelen. Próbáld újra.", "No se pudo adjuntar la foto. Inténtalo de nuevo.", "Échec de l’envoi. Veuillez réessayer."),
    PhotoWithCamera("Снять фото", "Take photo", "Fényképezés", "Tomar foto", "Prendre une photo"),
    GradeGoal("Целевой средний балл", "Target average", "Célátlag", "Media objetivo", "Moyenne visée"),
    FivesRequired("Нужно пятёрок с весом 1: %d", "Weight-one fives needed: %d", "Szükséges egyes súlyú ötösök: %d", "Cincos de peso uno necesarios: %d", "Nombre de 5 de coefficient 1 requis : %d"),
    AttachWork("Прикрепить работу", "Attach work", "Munka csatolása", "Adjuntar trabajo", "Joindre un devoir"),
    WorkAttached("Работа прикреплена", "Work attached", "Munka csatolva", "Trabajo adjuntado", "Devoir joint"),
    SoftSkills("Гибкие навыки", "Soft skills", "Személyes készségek", "Habilidades personales", "Compétences relationnelles"),
    SelfAssessment("Самооценка", "Self-assessment", "Önértékelés", "Autoevaluación", "Autoévaluation"),
    DeleteSurvey("Удалить самооценку?", "Delete self-assessment?", "Törli az önértékelést?", "¿Eliminar autoevaluación?", "Supprimer l’autoévaluation ?"),
    ServicesShort("Сервисы", "Services", "Szolgáltatások", "Servicios", "Services"),
    ScheduleShort("Уроки", "Classes", "Órák", "Clases", "Cours"),
    SchoolServices("Школьные сервисы", "School services", "Iskolai szolgáltatások", "Servicios escolares", "Services scolaires"),
    EventFeed("Лента событий", "Activity feed", "Eseménylista", "Actividad", "Fil d’activité"),
    Vacations("Каникулы", "School holidays", "Iskolai szünetek", "Vacaciones", "Vacances scolaires"),
    MedicalRecords("Справки ЕМИАС", "Medical records", "Orvosi igazolások", "Justificantes médicos", "Certificats médicaux"),
    SickLeave("По болезни", "Sick leave", "Betegség", "Por enfermedad", "Maladie"),
    Exemption("Освобождение", "Exemption", "Felmentés", "Exención", "Dispense"),
    ExamResults("Результаты ГИА", "Exam results", "Vizsgaeredmények", "Resultados de exámenes", "Résultats d’examen"),
    Clubs("Кружки", "Clubs", "Szakkörök", "Clubes", "Clubs"),
    LauncherIcon("Значок приложения", "App icon", "Alkalmazásikon", "Icono de aplicación", "Icône de l’application"),
    IconChangeFailed("Не удалось сменить значок", "Could not change icon", "Nem sikerült ikont váltani", "No se pudo cambiar el icono", "Impossible de changer d’icône"),
    AppWallpaper("Обои", "Wallpaper", "Háttérkép", "Fondo de pantalla", "Fond d’écran"),
    PickWallpaper("Выбрать изображение", "Choose image", "Kép kiválasztása", "Elegir imagen", "Choisir une image"),
    RemoveWallpaper("Убрать обои", "Remove wallpaper", "Háttérkép eltávolítása", "Quitar fondo", "Supprimer le fond"),
    InvalidWallpaper("Не удалось открыть изображение", "Could not open image", "A kép nem nyitható meg", "No se pudo abrir la imagen", "Impossible d’ouvrir l’image"),
    WallpaperDim("Затемнение", "Dimming", "Sötétítés", "Oscurecimiento", "Assombrissement"),
    WallpaperBlur("Размытие", "Blur", "Elmosás", "Desenfoque", "Flou"),
    CardOpacity("Непрозрачность карточек", "Card opacity", "Kártyák átlátszatlansága", "Opacidad de tarjetas", "Opacité des cartes"),
    AppTypeface("Шрифт", "Typeface", "Betűtípus", "Tipografía", "Police"),
    SystemTypeface("Системный", "System", "Rendszer", "Sistema", "Système"),
    SerifTypeface("С засечками", "Serif", "Talpas", "Con serifa", "Avec empattements"),
    MonoTypeface("Моноширинный", "Monospace", "Rögzített szélességű", "Monoespaciada", "Chasse fixe"),
    StartingTab("Стартовый экран", "Start screen", "Kezdőképernyő", "Pantalla inicial", "Écran de démarrage"),
    SeasonalEffects("Сезонные эффекты", "Seasonal effects", "Szezonális effektek", "Efectos estacionales", "Effets saisonniers"),
    WeatherNone("Выключены", "Off", "Ki", "Desactivados", "Désactivés"),
    WeatherHeader("В шапке", "Header", "Fejléc", "Cabecera", "En-tête"),
    WeatherBackground("На фоне", "Background", "Háttér", "Fondo", "Arrière-plan"),
    WeatherBlizzard("Метель", "Blizzard", "Hóvihar", "Ventisca", "Blizzard"),
    WeatherCustom("Свой режим", "Custom", "Egyéni", "Personalizado", "Personnalisé"),
    WeatherDots("Круги", "Circles", "Körök", "Círculos", "Cercles"),
    WeatherSnow("Снежинки", "Snowflakes", "Hópelyhek", "Copos", "Flocons"),
    WeatherRain("Дождь", "Rain", "Eső", "Lluvia", "Pluie"),
    WeatherFront("Поверх карточек", "Over cards", "Kártyák fölött", "Sobre las tarjetas", "Au-dessus des cartes"),
    WeatherCount("Число частиц", "Particle count", "Részecskék száma", "Cantidad de partículas", "Nombre de particules"),
    WeatherSpeed("Скорость", "Speed", "Sebesség", "Velocidad", "Vitesse"),
    WeatherWind("Ветер", "Wind", "Szél", "Viento", "Vent"),
    WeatherSize("Размер частиц", "Particle size", "Részecskeméret", "Tamaño de partículas", "Taille des particules"),
    NotifyNew("Новые оценки", "New grades", "Új jegyek", "Nuevas notas", "Nouvelles notes"),
    NotifyChanged("Исправления и комментарии", "Changes and comments", "Módosítások és megjegyzések", "Cambios y comentarios", "Modifications et commentaires"),
    NotifyPoints("Новые точки", "New provisional marks", "Új ideiglenes jegyek", "Nuevas notas provisionales", "Nouvelles notes provisoires"),
    NotifyExpiry("Срок точек в ближайшие два дня", "Provisional marks due within two days", "Két napon belül lejáró jegyek", "Notas provisionales que vencen en dos días", "Notes provisoires à régler sous deux jours"),
    NotifyFinal("Итоговые оценки", "Final grades", "Végső jegyek", "Notas finales", "Notes finales"),
    NotifyBirthday("Дни рождения одноклассников", "Classmates’ birthdays", "Osztálytársak születésnapjai", "Cumpleaños de compañeros", "Anniversaires des camarades"),
    NotifyQuiet("Тихие часы 22:00–08:00", "Quiet hours 22:00–08:00", "Csendes órák 22:00–08:00", "Horario silencioso 22:00–08:00", "Heures silencieuses 22:00–08:00"),
    NotifyInterval("Интервал проверки уведомлений", "Notification check interval", "Értesítés-ellenőrzés időköze", "Intervalo de notificaciones", "Intervalle de vérification des notifications"),
    NotifyTest("Пробное уведомление", "Test notification", "Próbaértesítés", "Notificación de prueba", "Notification de test"),
    DiaryAlertsCount("События в дневнике: %d", "Diary updates: %d", "Naplóesemények: %d", "Novedades del diario: %d", "Actualités du carnet : %d"),
    SyncInterval("Автообновление открытого дневника", "Refresh the open diary", "Nyitott napló frissítése", "Actualizar el diario abierto", "Actualiser le carnet ouvert"),
    MinuteInterval("%d мин", "%d min", "%d perc", "%d min", "%d min"),
    ReleaseAutoCheck("Проверять версию при запуске", "Check for app updates at launch", "Frissítések keresése indításkor", "Buscar actualizaciones al iniciar", "Vérifier les mises à jour au démarrage"),
    StarClassmates("Одноклассники", "Classmates", "Osztálytársak", "Compañeros", "Camarades"),
    StarRating("Рейтинг щедрости", "Generosity ranking", "Ajándékozási rangsor", "Clasificación de generosidad", "Classement de générosité"),
    StarReceived("Полученные", "Received", "Kapott", "Recibidos", "Reçus"),
    StarSent("Отправленные", "Sent", "Elküldött", "Enviados", "Envoyés"),
    StarTasks("Задания за звёзды", "Star tasks", "Csillagfeladatok", "Tareas por estrellas", "Missions étoiles"),
    StarWon("Выполненные", "Completed", "Teljesített", "Completadas", "Terminées"),
    StarClaim("Получить звёзды", "Claim stars", "Csillagok átvétele", "Recoger estrellas", "Recevoir les étoiles"),
    StarViewGift("Рассмотреть подарок", "View gift", "Ajándék megtekintése", "Ver regalo", "Voir le cadeau"),
    StarSelf("Себе", "Myself", "Magamnak", "Para mí", "À moi-même"),
    StarBalance("Баланс", "Balance", "Egyenleg", "Saldo", "Solde"),
    StarCost("Стоимость", "Price", "Ár", "Precio", "Prix"),
    StarFunds("Мало звёзд", "More stars needed", "Kevés csillag", "Faltan estrellas", "Étoiles insuffisantes"),
    StarFind("Имя или фамилия", "First or last name", "Név vagy vezetéknév", "Nombre o apellido", "Prénom ou nom"),
    StarCheckHistory("Перед повторной отправкой проверьте историю подарков.", "Check your gift history before sending again.", "Újraküldés előtt ellenőrizd az ajándékok előzményeit.", "Consulta el historial antes de volver a enviar.", "Consultez l’historique avant de renvoyer le cadeau."),
    StarDemoSend("Отправить в деморежиме", "Send in demo", "Küldés demóban", "Enviar en la demo", "Envoyer dans la démo"),
    StarRecipientClosed("Получение подарков закрыто", "Gifts are turned off", "Nem fogad ajándékot", "No acepta regalos", "Réception des cadeaux désactivée"),
    StarDaily("Подарок дня", "Daily gift", "Napi ajándék", "Regalo diario", "Cadeau du jour"),
    StarCode("Код МЭШ ID", "MESH ID code", "MESH ID kód", "Código MESH ID", "Code MESH ID"),
    StarRecipient("Получатель", "Recipient", "Címzett", "Destinatario", "Destinataire"),
    StarSend("Подарить", "Send gift", "Ajándékozás", "Enviar regalo", "Offrir"),
    StarAnonymous("Анонимно", "Anonymously", "Névtelenül", "Anónimamente", "Anonymement"),
    StarStudent("Ученик", "Student", "Tanuló", "Estudiante", "Élève"),
    StarLevel("Уровень", "Level", "Szint", "Nivel", "Niveau"),
    StarsLabel("Звёзды и подарки", "Stars and gifts", "Csillagok és ajándékok", "Estrellas y regalos", "Étoiles et cadeaux"),
    StarBirthday("День рождения", "Birthday", "Születésnap", "Cumpleaños", "Anniversaire"),
    StarSuccess("Готово", "Done", "Kész", "Listo", "Terminé"),
    StarMyClass("Мой класс", "My class", "Osztályom", "Mi clase", "Ma classe"),
    StarOtherClass("Классы школы", "School classes", "Iskolai osztályok", "Clases de la escuela", "Classes de l’école"),
    LocalClubs("На устройстве", "On device", "Az eszközön", "En este dispositivo", "Sur cet appareil"),
    LocalClubLabel("Личный кружок", "Personal club", "Saját szakkör", "Club personal", "Club personnel"),
    ClubAdd("Добавить кружок", "Add club", "Szakkör hozzáadása", "Añadir club", "Ajouter un club"),
    ClubTitle("Название кружка", "Club name", "Szakkör neve", "Nombre del club", "Nom du club"),
    ClubStart("Начало", "Start", "Kezdés", "Inicio", "Début"),
    ClubEnd("Конец", "End", "Vége", "Fin", "Fin"),
    ClubShow("В расписании", "Show in schedule", "Az órarendben", "Mostrar en horario", "Afficher dans l’emploi du temps"),
    ClubTimeHint("Введите время в формате 09:00. Конец занятия должен быть позже начала.", "Use 09:00 format. The end must be later than the start.", "Az idő formátuma 09:00. A befejezés a kezdés után legyen.", "Usa el formato 09:00. El fin debe ser posterior al inicio.", "Utilisez le format 09:00. La fin doit suivre le début."),
    ClubRoom("Место", "Location", "Helyszín", "Lugar", "Lieu"),
    ClubEdit("Изменить", "Edit", "Szerkesztés", "Editar", "Modifier"),
    ClubDelete("Удалить", "Delete", "Törlés", "Eliminar", "Supprimer"),
    ClubDeletePrompt("Удалить кружок из расписания?", "Delete this club from the schedule?", "Törli a szakkört az órarendből?", "¿Eliminar este club del horario?", "Supprimer ce club de l’emploi du temps ?"),
    ClubHint("Добавьте еженедельные занятия в своё расписание.", "Add weekly activities to your schedule.", "Adjon heti foglalkozásokat az órarendhez.", "Añade actividades semanales a tu horario.", "Ajoutez des activités hebdomadaires à votre emploi du temps."),
    ClubEnrolled("Мои кружки", "My clubs", "Szakköreim", "Mis clubes", "Mes clubs"),
    ClubOpen("Открыт набор", "Enrolment open", "Nyitott felvétel", "Inscripción abierta", "Inscriptions ouvertes"),
    ClubFree("Бесплатно", "Free", "Ingyenes", "Gratis", "Gratuit"),
    ClubPlaces("Свободные места", "Places available", "Szabad helyek", "Plazas libres", "Places libres"),
    ClubPerLesson("За занятие", "Per lesson", "Tanóránként", "Por clase", "Par séance"),
    ClubPerPeriod("За период", "Per term", "Időszakonként", "Por periodo", "Par période"),
    ClubAgeBoys("Возраст мальчиков", "Age for boys", "Fiúk életkora", "Edad para chicos", "Âge des garçons"),
    ClubAgeGirls("Возраст девочек", "Age for girls", "Lányok életkora", "Edad para chicas", "Âge des filles"),
    ClubDuration("Длительность (годы, месяцы, недели, дни)", "Duration (years, months, weeks, days)", "Időtartam (év, hónap, hét, nap)", "Duración (años, meses, semanas, días)", "Durée (années, mois, semaines, jours)"),
    StarPrevPage("Предыдущая страница", "Previous page", "Előző oldal", "Página anterior", "Page précédente"),
    StarNextPage("Следующая страница", "Next page", "Következő oldal", "Página siguiente", "Page suivante"),
    GiftStore("Витрина подарков", "Gift catalogue", "Ajándékok", "Catálogo de regalos", "Catalogue de cadeaux"),
    TrialExam("Пробный экзамен", "Mock exam", "Próbavizsga", "Simulacro", "Examen blanc"),
    ExamPoints("Баллы", "Score", "Pontszám", "Puntuación", "Points"),
    ExamThreshold("Порог", "Pass threshold", "Ponthatár", "Umbral", "Seuil"),
    ExamVariant("Вариант", "Variant", "Feladatsor", "Variante", "Variante"),
    ExamVideo("Видеоразбор", "Video explanation", "Videómagyarázat", "Explicación en vídeo", "Explication vidéo"),
    ExamWorkbook("Рабочая тетрадь", "Workbook", "Munkafüzet", "Cuaderno", "Cahier d’exercices"),
    ExamSolution("Отработка", "Practice material", "Gyakorlóanyag", "Material de práctica", "Entraînement"),
    ExamTest("Тест", "Test", "Teszt", "Prueba", "Test"),
    ExamPrep("Подготовка к ЕГЭ и ОГЭ", "Exam preparation", "Vizsgafelkészülés", "Preparación de exámenes", "Préparation aux examens"),
    Gradebook("Зачётная книжка", "College gradebook", "Tanulmányi könyv", "Expediente académico", "Livret scolaire"),
    CourseWork("Курсовые", "Coursework", "Évfolyamdolgozat", "Trabajos de curso", "Travaux de cours"),
    Practice("Практика", "Internships", "Szakmai gyakorlat", "Prácticas", "Stages"),
    FinalCertification("ГИА", "Final assessment", "Záróvizsga", "Evaluación final", "Évaluation finale"),
    Buffet("Буфет", "Cafeteria", "Büfé", "Cafetería", "Cafétéria"),
    MealHistory("История заказов за 30 дней", "30-day order history", "Rendelések az elmúlt 30 napban", "Pedidos de los últimos 30 días", "Commandes des 30 derniers jours"),
    CurrentAcademicYear("Текущий учебный год", "Current school year", "Jelenlegi tanév", "Curso actual", "Année scolaire en cours"),
    QrExpiredLabel("Срок действия QR истёк", "QR code expired", "A QR-kód lejárt", "Código QR caducado", "Code QR expiré"),
    DocumentSaved("Файл сохранён", "File saved", "Fájl mentve", "Archivo guardado", "Fichier enregistré"),
    ScheduleCompact("Компактное расписание", "Compact timetable", "Tömör órarend", "Horario compacto", "Emploi du temps compact"),
    ScheduleHideEmpty("Скрывать дни без занятий", "Hide days without classes", "Üres napok elrejtése", "Ocultar días sin clases", "Masquer les jours sans cours"),
    ScheduleHideExtra("Скрывать кружки и внеурочку", "Hide clubs and extracurricular classes", "Szakkörök elrejtése", "Ocultar actividades extraescolares", "Masquer les activités extrascolaires"),
    ExcusedAbsence("Уважительные", "Excused", "Igazolt", "Justificadas", "Justifiées"),
    UnexcusedAbsence("Без уведомления", "Unexcused", "Igazolatlan", "No justificadas", "Non justifiées"),
    PlannedAbsence("Запланированные", "Planned", "Tervezett", "Previstas", "Prévues"),
    ProfilePhoto("Фото профиля", "Profile photo", "Profilkép", "Foto de perfil", "Photo de profil"),
    DefaultPhoto("Основное фото", "Default photo", "Alapértelmezett kép", "Foto principal", "Photo principale"),
    UsePhoto("Сделать основным", "Set as default", "Beállítás alapértelmezettként", "Establecer como principal", "Définir par défaut"),
    UploadPhoto("Загрузить фото", "Upload photo", "Kép feltöltése", "Subir foto", "Importer une photo"),
    DeletePhoto("Удалить фото", "Delete photo", "Kép törlése", "Eliminar foto", "Supprimer la photo"),
    PhotoTooLarge("Максимальный размер фото — 10 МБ", "The maximum photo size is 10 MB", "A kép legfeljebb 10 MB lehet", "El tamaño máximo es de 10 MB", "La taille maximale est de 10 Mo"),
    DiagnosticRank("Рейтинг МЦКО", "Diagnostic rankings", "Diagnosztikai rangsor", "Clasificación diagnóstica", "Classement des évaluations"),
    RankingRegion("Регион", "Region", "Régió", "Región", "Région"),
    CollegeHours("ч", "h", "óra", "h", "h"),
    CreditPassed("Зачтено", "Passed", "Megfelelt", "Aprobado", "Validé"),
    CreditFailed("Не зачтено", "Not passed", "Nem felelt meg", "No aprobado", "Non validé"),
    AcademicDebt("Академическая задолженность", "Academic debt", "Tanulmányi elmaradás", "Asignatura pendiente", "Matière à rattraper"),
    CollegeCard("Студенческий билет", "Student card", "Diákigazolvány", "Carné de estudiante", "Carte étudiante"),
    ScheduleTab("Расписание", "Schedule", "Órarend", "Horario", "Agenda"),
    Email("Эл. почта", "Email", "E-mail", "Correo electrónico", "E-mail"),
    OpaqueToken("Непрозрачный", "Opaque", "Átlátszatlan", "Opaco", "Opaque"),
    MyTheme(
        "Моя тема",
        "My theme",
        "Saját téma",
        "Mi tema",
        "Mon thème"
    ),
    Midnight(
        "Полночь",
        "Midnight",
        "Éjfél",
        "Medianoche",
        "Minuit"
    ),
    Nebula(
        "Туманность",
        "Nebula",
        "Nebula",
        "Nebula",
        "Nébuleuse"
    ),
    Ocean(
        "Океан",
        "Ocean",
        "Óceán",
        "Océano",
        "Océan"
    ),
    Forest(
        "Лес",
        "Forest",
        "Erdő",
        "Bosque",
        "Forêt"
    ),
    Sunset(
        "Закат",
        "Sunset",
        "Naplemente",
        "Atardecer",
        "Crépuscule"
    ),
    Light(
        "Светлая",
        "Light",
        "Világos",
        "Claro",
        "Clair"
    ),
    SystemColours(
        "Динамическая (M3E)",
        "System colours",
        "Rendszerszínek",
        "Colores del sistema",
        "Couleurs du système"
    ),
    Lavender(
        "Лаванда",
        "Lavender",
        "Levendula",
        "Lavanda",
        "Lavande"
    ),
    Amber(
        "Янтарь",
        "Amber",
        "Borostyán",
        "Ámbar",
        "Ambre"
    ),
    Glacier(
        "Ледник",
        "Glacier",
        "Gleccser",
        "Glaciar",
        "Glacier"
    ),
    CherryBlossom(
        "Сакура",
        "Cherry blossom",
        "Cseresznyevirág",
        "Flor de cerezo",
        "Fleur de cerisier"
    ),
    Graphite(
        "Графит",
        "Graphite",
        "Grafit",
        "Grafito",
        "Graphite"
    ),
    Amoled(
        "AMOLED (чёрно-синяя)",
        "AMOLED (black-blue)",
        "AMOLED (fekete-kék)",
        "AMOLED (negro azul)",
        "AMOLED (noir bleu)"
    ),
    UpToDate(
        "Обновлений нет",
        "Up to date",
        "Nincs frissítés",
        "No hay actualizaciones",
        "Aucune mise à jour"
    ),
    Appearance(
        "Оформление",
        "Appearance",
        "Megjelenés",
        "Apariencia",
        "Apparence"
    ),
    Design(
        "Дизайн",
        "Design",
        "Dizájn",
        "Diseño",
        "Design"
    ),
    DesignPlain(
        "M3E (стандартный)",
        "M3E (standard)",
        "M3E (szabványos)",
        "M3E (estándar)",
        "M3E (standard)"
    ),
    DesignPlainHint(
        "Material 3 Expressive; в альбомной ориентации панель переезжает влево",
        "Material 3 Expressive; the navigation bar moves to the left in landscape",
        "Material 3 Expressive; fekvő tájolásban a navigációs sáv balra kerül",
        "Material 3 Expressive; en horizontal, la barra de navegación pasa a la izquierda",
        "Material 3 Expressive ; en mode paysage, la barre de navigation passe à gauche"
    ),
    DesignLiquid(
        "Жидкое стекло",
        "Liquid glass",
        "Folyékony üveg",
        "Vidrio líquido",
        "Verre liquide"
    ),
    DesignLiquidHint(
        "Оптическое стекло и живая линза в панели навигации (может подтормаживать)",
        "Optical glass panels with a live lens navigation bar (may lag on some devices)",
        "Optikai üveg és élő lencse a navigációs sávon (lassulást okozhat)",
        "Cristal óptico con barra de navegación de lente en vivo (puede ir lento)",
        "Verre optique avec barre de navigation à lentille (peut ralentir l’appareil)"
    ),
    DesignLiquidLagWarning(
        "Жидкое стекло использует живой рендеринг преломления в панели навигации и анимациях и может подтормаживать на некоторых устройствах.",
        "Liquid glass uses live refraction in the navigation bar and animations and may lag on some devices.",
        "A folyékony üveg élő fénytörést használ a navigációs sávon és az animációknál, ezért egyes eszközökön szaggathat.",
        "El vidrio líquido usa refracción en vivo en la barra de navegación y animaciones, por lo que puede ir lento en algunos dispositivos.",
        "Le verre liquide utilise une réfraction en direct dans la barre de navigation et les animations, ce qui peut ralentir certains appareils."
    ),
    ThemeName(
        "Название своей темы",
        "Theme name",
        "Téma neve",
        "Nombre del tema",
        "Nom du thème"
    ),
    AccentBackgroundSurfaceHex(
        "Акцент, фон, поверхность (HEX)",
        "Accent, background, surface (HEX)",
        "Kiemelés, háttér, felület (HEX)",
        "Acento, fondo, superficie (HEX)",
        "Accent, fond, surface (HEX)"
    ),
    CustomPaletteExample(
        "Пример: 67E8F9,071923,102A3A",
        "Example: 67E8F9,071923,102A3A",
        "Példa: 67E8F9,071923,102A3A",
        "Ejemplo: 67E8F9,071923,102A3A",
        "Exemple : 67E8F9,071923,102A3A"
    ),
    ApplyTheme(
        "Применить свою тему",
        "Apply theme",
        "Téma alkalmazása",
        "Aplicar tema",
        "Appliquer le thème"
    ),
    Language(
        "Язык",
        "Language",
        "Nyelv",
        "Idioma",
        "Langue"
    ),
    Application(
        "Приложение",
        "Application",
        "Alkalmazás",
        "Aplicación",
        "Application"
    ),
    Server(
        "Сервер",
        "Server",
        "Kiszolgáló",
        "Servidor",
        "Serveur"
    ),
    Storage(
        "Хранилище",
        "Storage",
        "Tárhely",
        "Almacenamiento",
        "Stockage"
    ),
    Encrypted(
        "зашифровано",
        "encrypted",
        "titkosított",
        "cifrado",
        "chiffré"
    ),
    Private(
        "приватное",
        "private",
        "privát",
        "privado",
        "privé"
    ),
    NameCache(
        "Кэш имён",
        "Name cache",
        "Névgyorsítótár",
        "Caché de nombres",
        "Cache des noms"
    ),
    Enabled(
        "включён",
        "enabled",
        "bekapcsolva",
        "activada",
        "activé"
    ),
    Vibration(
        "Вибрация",
        "Vibration",
        "Rezgés",
        "Vibración",
        "Vibration"
    ),
    UpdateChannel(
        "Канал обновлений",
        "Update channel",
        "Frissítési csatorna",
        "Canal de actualizaciones",
        "Canal de mise à jour"
    ),
    Stable(
        "Релизы",
        "Stable",
        "Stabil",
        "Estables",
        "Stables"
    ),
    PreReleases(
        "Пререлизы",
        "Pre-releases",
        "Előzetes",
        "Preliminares",
        "Préversions"
    ),
    IncludesBetaRcAndNightlyBuildsCheckManually(
        "Пререлизы — nightly из main и beta/rc. Nightly без авто-предупреждений.",
        "Includes beta, RC and nightly builds. Check manually for nightly updates.",
        "Béta-, RC- és éjszakai kiadások. Az éjszakai frissítéseket kézzel keresheti.",
        "Incluye versiones beta, RC y nocturnas. Busca las nocturnas manualmente.",
        "Inclut les versions bêta, RC et nocturnes. Recherchez manuellement les versions nocturnes."
    ),
    CheckForUpdates(
        "Проверить обновления сейчас",
        "Check for updates",
        "Frissítések keresése",
        "Buscar actualizaciones",
        "Rechercher des mises à jour"
    ),
    MeshToken(
        "Токен МЭШ",
        "MESH token",
        "MESH-token",
        "Token de MESH",
        "Jeton MESH"
    ),
    MaskedToken(
        "Маска",
        "Masked token",
        "Maszkolt token",
        "Token oculto",
        "Jeton masqué"
    ),
    Type(
        "Тип",
        "Type",
        "Típus",
        "Tipo",
        "Type"
    ),
    Length(
        "Длина",
        "Length",
        "Hossz",
        "Longitud",
        "Longueur"
    ),
    Expires(
        "Истекает",
        "Expires",
        "Lejárat",
        "Caduca",
        "Expiration"
    ),
    MeshCouldNotRenewYourTokenSignIn(
        "МЭШ не выдал новый токен. Возможно, сессия завершена — войдите заново.",
        "MESH could not renew your token. Sign in again.",
        "A MESH nem újította meg a tokent. Jelentkezzen be újra.",
        "MESH no pudo renovar el token. Vuelve a iniciar sesión.",
        "MESH n’a pas pu renouveler le jeton. Reconnectez-vous."
    ),
    TokenRefreshed(
        "Токен обновлён",
        "Token refreshed",
        "Token frissítve",
        "Token renovado",
        "Jeton renouvelé"
    ),
    RefreshToken(
        "Обновить токен",
        "Refresh token",
        "Token frissítése",
        "Renovar token",
        "Renouveler le jeton"
    ),
    Account(
        "Аккаунт",
        "Account",
        "Fiók",
        "Cuenta",
        "Compte"
    ),
    ProfileLoaded(
        "Профиль загружен",
        "Profile loaded",
        "Profil betöltve",
        "Perfil cargado",
        "Profil chargé"
    ),
    ProfileNotLoadedYet(
        "Профиль ещё не загружен",
        "Profile not loaded yet",
        "A profil még nincs betöltve",
        "Perfil pendiente de carga",
        "Profil en attente de chargement"
    ),
    SignOutAndDeleteToken(
        "Выйти и удалить токен",
        "Sign out and delete token",
        "Kijelentkezés és a token törlése",
        "Cerrar sesión y eliminar el token",
        "Se déconnecter et supprimer le jeton"
    ),
    UpdateAvailable(
        "Доступно обновление",
        "Update available",
        "Frissítés érhető el",
        "Actualización disponible",
        "Mise à jour disponible"
    ),
    UpdateVersionAvailable(
        "На GitHub уже есть версия %s. Можно скачать и установить её.",
        "Version %s is ready to download on GitHub.",
        "A(z) %s verzió letölthető a GitHubról.",
        "La versión %s está disponible en GitHub.",
        "La version %s est disponible sur GitHub."
    ),
    Download(
        "Скачать",
        "Download",
        "Letöltés",
        "Descargar",
        "Télécharger"
    ),
    Later(
        "Позже",
        "Later",
        "Később",
        "Más tarde",
        "Plus tard"
    ),
    Profile(
        "Профиль",
        "Profile",
        "Profil",
        "Perfil",
        "Profil"
    ),
    SignOut(
        "Выйти",
        "Sign out",
        "Kijelentkezés",
        "Cerrar sesión",
        "Se déconnecter"
    ),
    Retry(
        "Повторить",
        "Retry",
        "Újra",
        "Reintentar",
        "Réessayer"
    ),
    Student(
        "Ученик",
        "Student",
        "Tanuló",
        "Alumno",
        "Élève"
    ),
    FullName(
        "ФИО",
        "Full name",
        "Teljes név",
        "Nombre completo",
        "Nom complet"
    ),
    Class(
        "Класс",
        "Class",
        "Osztály",
        "Clase",
        "Classe"
    ),
    School(
        "Школа",
        "School",
        "Iskola",
        "Escuela",
        "École"
    ),
    Phone(
        "Телефон",
        "Phone",
        "Telefon",
        "Teléfono",
        "Téléphone"
    ),
    Children(
        "Дети",
        "Children",
        "Gyermekek",
        "Hijos",
        "Enfants"
    ),
    Parent(
        "Родитель",
        "Parent",
        "Szülő",
        "Progenitor",
        "Parent"
    ),
    Expired(
        " (истёк)",
        " (expired)",
        " (lejárt)",
        " (caducado)",
        " (expiré)"
    ),
    Close(
        "Закрыть",
        "Close",
        "Bezárás",
        "Cerrar",
        "Fermer"
    ),
    Grade(
        "Оценка",
        "Grade",
        "Jegy",
        "Nota",
        "Note"
    ),
    Teacher(
        "Учитель",
        "Teacher",
        "Tanár",
        "Docente",
        "Enseignant"
    ),
    Weight(
        "Вес",
        "Weight",
        "Súly",
        "Peso",
        "Poids"
    ),
    ControlForm(
        "Форма контроля",
        "Control form",
        "Ellenőrzés formája",
        "Forma de control",
        "Forme de contrôle"
    ),
    PointMark(
        "Балльная оценка",
        "Point grade",
        "Pontérték",
        "Nota por puntos",
        "Note par points"
    ),
    Yes(
        "Да",
        "Yes",
        "Igen",
        "Sí",
        "Oui"
    ),
    No(
        "Нет",
        "No",
        "Nem",
        "No",
        "Non"
    ),
    Topic(
        "Тема",
        "Topic",
        "Téma",
        "Tema",
        "Sujet"
    ),
    Comment(
        "Комментарий",
        "Comment",
        "Megjegyzés",
        "Comentario",
        "Commentaire"
    ),
    MarkCreatedAt(
        "Выставлено",
        "Created",
        "Kiállítva",
        "Publicada",
        "Attribuée"
    ),
    MarkUpdatedAt(
        "Обновлено",
        "Updated",
        "Frissítve",
        "Actualizada",
        "Mise à jour"
    ),
    MarkHistory(
        "История изменений",
        "Change history",
        "Változások előzményei",
        "Historial de cambios",
        "Historique des modifications"
    ),
    MarkHistoryUpdated(
        "Оценка обновлена",
        "Grade updated",
        "A jegy frissítve",
        "Nota actualizada",
        "Note mise à jour"
    ),
    ClassResultsStudents(
        "Результаты по классу (%s учеников)",
        "Class results · %s students",
        "Osztályeredmények · %s tanuló",
        "Resultados de clase · %s alumnos",
        "Résultats de la classe · %s élèves"
    ),
    LoadingStudentProfile(
        "Загружаем профиль ученика…",
        "Loading student profile…",
        "Tanulói profil betöltése…",
        "Cargando el perfil del alumno…",
        "Chargement du profil de l’élève…"
    ),
    DailyMenu(
        "Меню на день",
        "Daily menu",
        "Napi menü",
        "Menú del día",
        "Menu du jour"
    ),
    Paid(
        "Платное",
        "Paid",
        "Fizetős",
        "De pago",
        "Payant"
    ),
    Subsidised(
        "Льготное",
        "Subsidised",
        "Támogatott",
        "Subvencionado",
        "Subventionné"
    ),
    NoMenuForThisDay(
        "Меню на этот день недоступно.",
        "No menu for this day.",
        "Ezen a napon nincs menü.",
        "No hay menú para este día.",
        "Aucun menu pour ce jour."
    ),
    PreOrders(
        "Предзаказы",
        "Pre-orders",
        "Előrendelések",
        "Pedidos anticipados",
        "Précommandes"
    ),
    Breakfast(
        "Завтрак",
        "Breakfast",
        "Reggeli",
        "Desayuno",
        "Petit-déjeuner"
    ),
    MorningSnack(
        "Второй завтрак",
        "Morning snack",
        "Tízórai",
        "Almuerzo de media mañana",
        "Collation du matin"
    ),
    Lunch(
        "Обед",
        "Lunch",
        "Ebéd",
        "Comida",
        "Déjeuner"
    ),
    AfternoonSnack(
        "Полдник",
        "Afternoon snack",
        "Uzsonna",
        "Merienda",
        "Goûter"
    ),
    Dinner(
        "Ужин",
        "Dinner",
        "Vacsora",
        "Cena",
        "Dîner"
    ),
    Meal(
        "Приём пищи",
        "Meal",
        "Étkezés",
        "Comida",
        "Repas"
    ),
    AccountBalance(
        "Баланс лицевого счёта",
        "Account balance",
        "Számlaegyenleg",
        "Saldo de la cuenta",
        "Solde du compte"
    ),
    Unavailable(
        "Недоступен",
        "Unavailable",
        "Nem elérhető",
        "No disponible",
        "Indisponible"
    ),
    DailyLimit(
        "Лимит в день: ",
        "Daily limit: ",
        "Napi keret: ",
        "Límite diario: ",
        "Plafond quotidien : "
    ),
    PreOrder(
        "Предзаказ",
        "Pre-order",
        "Előrendelés",
        "Pedido anticipado",
        "Précommande"
    ),
    SubsidisedMeals(
        "Льготное питание",
        "Subsidised meals",
        "Támogatott étkezés",
        "Comidas subvencionadas",
        "Repas subventionnés"
    ),
    Available(
        "доступно",
        "available",
        "elérhető",
        "disponible",
        "disponible"
    ),
    UnavailableLabel(
        "недоступно",
        "unavailable",
        "nem elérhető",
        "no disponible",
        "indisponible"
    ),
    Mon(
        "Пн",
        "Mon",
        "H",
        "Lun",
        "Lun"
    ),
    Tue(
        "Вт",
        "Tue",
        "K",
        "Mar",
        "Mar"
    ),
    Wed(
        "Ср",
        "Wed",
        "Sze",
        "Mié",
        "Mer"
    ),
    Thu(
        "Чт",
        "Thu",
        "Cs",
        "Jue",
        "Jeu"
    ),
    Fri(
        "Пт",
        "Fri",
        "P",
        "Vie",
        "Ven"
    ),
    Sat(
        "Сб",
        "Sat",
        "Szo",
        "Sáb",
        "Sam"
    ),
    Sun(
        "Вс",
        "Sun",
        "V",
        "Dom",
        "Dim"
    ),
    G(
        "г",
        "g",
        "g",
        "g",
        "g"
    ),
    Kcal(
        "ккал",
        "kcal",
        "kcal",
        "kcal",
        "kcal"
    ),
    Dishes(
        "блюд: ",
        "dishes: ",
        "ételek: ",
        "platos: ",
        "plats : "
    ),
    Order(
        "Заказ",
        "Order",
        "Rendelés",
        "Pedido",
        "Commande"
    ),
    ByDate(
        "По дате",
        "By date",
        "Dátum szerint",
        "Por fecha",
        "Par date"
    ),
    BySubject(
        "По предмету",
        "By subject",
        "Tantárgy szerint",
        "Por asignatura",
        "Par matière"
    ),
    FinalGrades(
        "Итоговые",
        "Final grades",
        "Zárójegyek",
        "Notas finales",
        "Notes finales"
    ),
    NoGradedSubjects(
        "Предметов с оценками нет",
        "No graded subjects",
        "Nincs osztályozott tantárgy",
        "No hay asignaturas con notas",
        "Aucune matière avec des notes"
    ),
    NoGradesInThisPeriod(
        "Оценок за период нет",
        "No grades in this period",
        "Nincs jegy ebben az időszakban",
        "No hay notas en este periodo",
        "Aucune note pour cette période"
    ),
    NoMoreGrades(
        "Больше оценок нет",
        "No more grades",
        "Nincs több jegy",
        "No hay más notas",
        "Fin des notes"
    ),
    GradeDistribution(
        "Распределение оценок",
        "Grade distribution",
        "Jegyek eloszlása",
        "Distribución de notas",
        "Répartition des notes"
    ),
    NumberOfGradesByScore(
        "Число оценок каждой отметки",
        "Number of grades by score",
        "Jegyek száma pontszámonként",
        "Cantidad de notas por puntuación",
        "Nombre de notes par résultat"
    ),
    NotEnoughDataForAChart(
        "Недостаточно данных для построения графика",
        "Not enough data for a chart",
        "Nincs elég adat a grafikonhoz",
        "Datos insuficientes para el gráfico",
        "Données insuffisantes pour le graphique"
    ),
    WeeklyTrend(
        "Динамика по неделям",
        "Weekly trend",
        "Heti alakulás",
        "Evolución semanal",
        "Évolution hebdomadaire"
    ),
    WeeklyAverageScaleFromTo(
        "Средний балл за неделю · шкала от 2 до 5",
        "Weekly average · scale from 2 to 5",
        "Heti átlag · 2–5 skála",
        "Media semanal · escala de 2 a 5",
        "Moyenne hebdomadaire · échelle de 2 à 5"
    ),
    NoGradesToPlotForThisPeriod(
        "За выбранный период нет оценок для графика",
        "No grades to plot for this period",
        "Nincs ábrázolható jegy ebben az időszakban",
        "No hay notas que mostrar en este periodo",
        "Aucune note à afficher pour cette période"
    ),
    FinalResults(
        "Итоговые оценки",
        "Final results",
        "Záróeredmények",
        "Calificaciones finales",
        "Résultats finaux"
    ),
    QuarterlyAndAnnualGradesBySubject(
        "Четверти и годовая по предметам",
        "Quarterly and annual grades by subject",
        "Negyedéves és éves jegyek tantárgyanként",
        "Notas trimestrales y anuales por asignatura",
        "Notes trimestrielles et annuelles par matière"
    ),
    SchoolYear(
        "Учебный год",
        "School year",
        "Tanév",
        "Curso escolar",
        "Année scolaire"
    ),
    Current(
        "%s · текущий",
        "%s · current",
        "%s · aktuális",
        "%s · actual",
        "%s · en cours"
    ),
    NoFinalGradesForThisYear(
        "Итоговых оценок за этот год нет",
        "No final grades for this year",
        "Nincs zárójegy erre az évre",
        "No hay notas finales de este curso",
        "Aucune note finale pour cette année"
    ),
    FinalGradesHaveYetToBePosted(
        "За этот год итоговые оценки ещё не выставлены",
        "Final grades have yet to be posted",
        "Még nem adták meg a zárójegyeket",
        "Aún no se han publicado las notas finales",
        "Les notes finales ne sont pas encore publiées"
    ),
    Subject(
        "Предмет",
        "Subject",
        "Tantárgy",
        "Asignatura",
        "Matière"
    ),
    Year(
        "Год",
        "Year",
        "Év",
        "Año",
        "Année"
    ),
    SubjectNotFound(
        "Предмет не найден",
        "Subject not found",
        "A tantárgy nem található",
        "Asignatura no encontrada",
        "Matière introuvable"
    ),
    NoGradesForThisSubject(
        "Оценок по этому предмету нет",
        "No grades for this subject",
        "Nincs jegy ebből a tantárgyból",
        "No hay notas de esta asignatura",
        "Aucune note dans cette matière"
    ),
    Average(
        "Средний: %s",
        "Average: %s",
        "Átlag: %s",
        "Media: %s",
        "Moyenne : %s"
    ),
    Grades(
        "Оценок: %s",
        "Grades: %s",
        "Jegyek: %s",
        "Notas: %s",
        "Notes : %s"
    ),
    YearLabel(
        "Год: %s",
        "Year: %s",
        "Év: %s",
        "Año: %s",
        "Année : %s"
    ),
    AverageScore(
        "Средний",
        "Average",
        "Átlag",
        "Media",
        "Moyenne"
    ),
    GradeCount(
        "Оценок",
        "Grade count",
        "Jegyek száma",
        "Cantidad de notas",
        "Nombre de notes"
    ),
    TrendRising(
        "Динамика: рост",
        "Trend: rising",
        "Javuló tendencia",
        "Tendencia al alza",
        "Tendance à la hausse"
    ),
    TrendFalling(
        "Динамика: снижение",
        "Trend: falling",
        "Romló tendencia",
        "Tendencia a la baja",
        "Tendance à la baisse"
    ),
    Month(
        "Месяц",
        "Month",
        "Hónap",
        "Mes",
        "Mois"
    ),
    MyRank(
        "Моё место",
        "My rank",
        "Helyezésem",
        "Mi puesto",
        "Mon rang"
    ),
    Of(
        "из %s",
        "of %s",
        "összesen %s",
        "de %s",
        "sur %s"
    ),
    MyScore(
        "Мой балл",
        "My score",
        "Pontszámom",
        "Mi nota",
        "Mon score"
    ),
    Median(
        "медиана %s",
        "median %s",
        "medián %s",
        "mediana %s",
        "médiane %s"
    ),
    Overall(
        "Общий",
        "Overall",
        "Összesített",
        "General",
        "Général"
    ),
    NoDataForThisDate(
        "Нет данных за эту дату",
        "No data for this date",
        "Nincs adat ezen a napon",
        "No hay datos para esta fecha",
        "Aucune donnée à cette date"
    ),
    Unnamed(
        "Без имени",
        "Unnamed",
        "Névtelen",
        "Sin nombre",
        "Sans nom"
    ),
    Me(
        "это я",
        "me",
        "én",
        "yo",
        "moi"
    ),
    High(
        "сильный",
        "high",
        "magas",
        "alto",
        "élevé"
    ),
    AverageRank(
        "средний",
        "average",
        "közepes",
        "medio",
        "moyen"
    ),
    Rising(
        "рост",
        "rising",
        "emelkedik",
        "sube",
        "en hausse"
    ),
    Falling(
        "снижение",
        "falling",
        "csökken",
        "baja",
        "en baisse"
    ),
    StableLabel(
        "стабильно",
        "stable",
        "változatlan",
        "estable",
        "stable"
    ),
    NoData(
        "нет данных",
        "no data",
        "nincs adat",
        "sin datos",
        "aucune donnée"
    ),
    NoLessons(
        "Нет уроков",
        "No lessons",
        "Nincs tanóra",
        "No hay clases",
        "Aucun cours"
    ),
    Lesson(
        "%s урок",
        "Lesson %s",
        "%s. óra",
        "Clase %s",
        "Cours %s"
    ),
    LessonLabel(
        "Урок",
        "Lesson",
        "Tanóra",
        "Clase",
        "Cours"
    ),
    Homework(
        "ДЗ: %s",
        "Homework: %s",
        "Házi feladat: %s",
        "Tarea: %s",
        "Devoir : %s"
    ),
    Ranking(
        "Рейтинг",
        "Ranking",
        "Rangsor",
        "Clasificación",
        "Classement"
    ),
    GradesTab(
        "Оценки",
        "Grades",
        "Jegyek",
        "Notas",
        "Notes"
    ),
    HomeworkLabel(
        "Домашние задания",
        "Homework",
        "Házi feladatok",
        "Tareas",
        "Devoirs"
    ),
    Schedule(
        "Расписание",
        "Schedule",
        "Órarend",
        "Horario",
        "Emploi du temps"
    ),
    MealsAndBalance(
        "Еда и баланс",
        "Meals and balance",
        "Étkezések és egyenleg",
        "Comidas y saldo",
        "Repas et solde"
    ),
    Settings(
        "Настройки",
        "Settings",
        "Beállítások",
        "Ajustes",
        "Réglages"
    ),
    MeshRanking(
        "МЭШ Рейтинг",
        "MESH Ranking",
        "MESH-rangsor",
        "Clasificación MESH",
        "Classement MESH"
    ),
    SettingsAndProfile(
        "Настройки и профиль",
        "Settings and profile",
        "Beállítások és profil",
        "Ajustes y perfil",
        "Réglages et profil"
    ),
    Tasks(
        "ДЗ",
        "Tasks",
        "Feladatok",
        "Tareas",
        "Devoirs"
    ),
    Meals(
        "Еда",
        "Meals",
        "Étkezés",
        "Comidas",
        "Repas"
    ),
    SignInToMesh(
        "Вход в МЭШ",
        "Sign in to MESH",
        "MESH-bejelentkezés",
        "Acceder a MESH",
        "Connexion à MESH"
    ),
    Open(
        "Откройте: %s",
        "Open: %s",
        "Megnyitás: %s",
        "Abre: %s",
        "Ouvrez : %s"
    ),
    Subjects(
        "Предметы",
        "Subjects",
        "Tantárgyak",
        "Asignaturas",
        "Matières"
    ),
    NoSubjectsFound(
        "Предметы не найдены",
        "No subjects found",
        "Nem találhatók tantárgyak",
        "No se encontraron asignaturas",
        "Aucune matière trouvée"
    ),
    Rank(
        "место #%s",
        "rank #%s",
        "%s. hely",
        "puesto %s",
        "rang %s"
    ),
    Exam(
        "экзамен",
        "exam",
        "vizsga",
        "examen",
        "examen"
    ),
    Cancel(
        "Отмена",
        "Cancel",
        "Mégse",
        "Cancelar",
        "Annuler"
    ),
    Today(
        "Сегодня",
        "Today",
        "Ma",
        "Hoy",
        "Aujourd’hui"
    ),
    Tomorrow(
        "Завтра",
        "Tomorrow",
        "Holnap",
        "Mañana",
        "Demain"
    ),
    Yesterday(
        "Вчера",
        "Yesterday",
        "Tegnap",
        "Ayer",
        "Hier"
    ),
    DayAfterTomorrow(
        "Послезавтра",
        "Day after tomorrow",
        "Holnapután",
        "Pasado mañana",
        "Après-demain"
    ),
    DayBeforeYesterday(
        "Позавчера",
        "Day before yesterday",
        "Tegnapelőtt",
        "Anteayer",
        "Avant-hier"
    ),
    DueOnDate(
        "На день",
        "Due on date",
        "Határidő szerint",
        "Por entrega",
        "À rendre"
    ),
    Assigned(
        "Задано",
        "Assigned",
        "Kiadás szerint",
        "Asignadas",
        "Donnés"
    ),
    NoHomeworkDueToday(
        "На этот день домашнего задания нет",
        "No homework due today",
        "Erre a napra nincs házi feladat",
        "No hay tareas para este día",
        "Aucun devoir à rendre ce jour"
    ),
    NoHomeworkAssignedOnThisDay(
        "В этот день ничего не задавали",
        "No homework assigned on this day",
        "Ezen a napon nem adtak házi feladatot",
        "No se asignaron tareas ese día",
        "Aucun devoir donné ce jour"
    ),
    Assignment(
        "Задание",
        "Assignment",
        "Feladat",
        "Tarea",
        "Devoir"
    ),
    Due(
        "до %s",
        "due %s",
        "határidő: %s",
        "entrega: %s",
        "pour le %s"
    ),
    AssignmentCopied(
        "Текст задания скопирован",
        "Assignment copied",
        "Feladat másolva",
        "Tarea copiada",
        "Devoir copié"
    ),
    Copy(
        "Копировать",
        "Copy",
        "Másolás",
        "Copiar",
        "Copier"
    ),
    Copied(
        "Скопировано",
        "Copied",
        "Másolva",
        "Copiado",
        "Copié"
    ),
    AssignedLabel(
        "Задано: %s",
        "Assigned: %s",
        "Kiadva: %s",
        "Asignada: %s",
        "Donné le %s"
    ),
    DueLabel(
        "Сдать до: %s",
        "Due: %s",
        "Határidő: %s",
        "Entrega: %s",
        "À rendre le %s"
    ),
    MaterialsAndDigitalHomework(
        "Материалы и ЦДЗ",
        "Materials and digital homework",
        "Anyagok és digitális feladatok",
        "Materiales y tareas digitales",
        "Documents et devoirs numériques"
    ),
    Material(
        "Материал",
        "Material",
        "Tananyag",
        "Material",
        "Document"
    ),
    Opening(
        "Открываем…",
        "Opening…",
        "Megnyitás…",
        "Abriendo…",
        "Ouverture…"
    ),
    TapToOpen(
        "%s · нажмите, чтобы открыть",
        "%s · tap to open",
        "%s · koppintson a megnyitáshoz",
        "%s · toca para abrir",
        "%s · touchez pour ouvrir"
    ),
    TapToOpenLabel(
        "Нажмите, чтобы открыть",
        "Tap to open",
        "Koppintson a megnyitáshoz",
        "Toca para abrir",
        "Touchez pour ouvrir"
    ),
    Files(
        "Файлы",
        "Files",
        "Fájlok",
        "Archivos",
        "Fichiers"
    ),
    File(
        "Файл",
        "File",
        "Fájl",
        "Archivo",
        "Fichier"
    ),
    FileNumber(
        "Файл %d",
        "File %d",
        "%d. fájl",
        "Archivo %d",
        "Fichier %d"
    ),
    MarkFiles(
        "Файлы к оценке",
        "Grade files",
        "Értékeléshez csatolt fájlok",
        "Archivos de la nota",
        "Fichiers de la note"
    ),
    StudentWorkFiles(
        "Работа ученика",
        "Student work",
        "Tanulói munka",
        "Trabajo del alumno",
        "Travail de l’élève"
    ),
    CouldNotOpenFile(
        "Не удалось открыть файл",
        "Could not open file",
        "A fájl nem nyitható meg",
        "No se pudo abrir el archivo",
        "Impossible d’ouvrir le fichier"
    ),
    CouldNotOpenLink(
        "Не удалось открыть ссылку",
        "Could not open link",
        "A hivatkozás nem nyitható meg",
        "No se pudo abrir el enlace",
        "Impossible d’ouvrir le lien"
    ),
    ConfirmationTimedOut(
        "Время ожидания подтверждения истекло",
        "Confirmation timed out",
        "Lejárt a jóváhagyási idő",
        "Se agotó el tiempo de confirmación",
        "Le délai de confirmation a expiré"
    ),
    MeshDidNotIssueATokenCheckYour(
        "МЭШ не выдал токен. Возможно, нужен код из письма или подтверждение доверия браузеру.",
        "MESH did not issue a token. Check your email or confirm browser trust.",
        "A MESH nem adott tokent. Ellenőrizze az e-mailt vagy jelölje megbízhatónak a böngészőt.",
        "MESH no emitió un token. Revisa el correo o confirma la confianza en el navegador.",
        "MESH n’a pas émis de jeton. Vérifiez vos e-mails ou autorisez le navigateur."
    ),
    MeshDidNotReturnAQrLinkTry(
        "МЭШ не выдал QR-ссылку. Попробуйте ещё раз.",
        "MESH did not return a QR link. Try again.",
        "Nem érkezett QR-hivatkozás. Próbálja újra.",
        "MESH no devolvió un enlace QR. Inténtalo de nuevo.",
        "Aucun lien QR reçu. Réessayez."
    ),
    MissingCommand(
        "нет command",
        "missing command",
        "hiányzó parancs",
        "falta el comando",
        "commande manquante"
    ),
    QrSignInUnavailableTryAgain(
        "МЭШ не включил QR-вход (ответ: %s). Попробуйте ещё раз.",
        "QR sign-in unavailable (%s). Try again.",
        "A QR-belépés nem érhető el (%s). Próbálja újra.",
        "Acceso QR no disponible (%s). Inténtalo de nuevo.",
        "Connexion QR indisponible (%s). Réessayez."
    ),
    OpenTheLinkAndApproveSignInIn(
        "Откройте ссылку и подтвердите вход в приложении МЭШ.",
        "Open the link and approve sign-in in MESH.",
        "Nyissa meg a hivatkozást és hagyja jóvá a belépést a MESH-ben.",
        "Abre el enlace y confirma el acceso en MESH.",
        "Ouvrez le lien et confirmez la connexion dans MESH."
    ),
    CodeScannedApproveSignInInMesh(
        "Код отсканирован — подтвердите вход в приложении МЭШ.",
        "Code scanned. Approve sign-in in MESH.",
        "Kód beolvasva. Hagyja jóvá a belépést a MESH-ben.",
        "Código escaneado. Confirma el acceso en MESH.",
        "Code scanné. Confirmez la connexion dans MESH."
    ),
    ApprovedSigningIn(
        "Подтверждено, завершаем вход...",
        "Approved. Signing in…",
        "Jóváhagyva. Bejelentkezés…",
        "Confirmado. Accediendo…",
        "Confirmation reçue. Connexion…"
    ),
    LinkExpiredRequestingAnother(
        "Ссылка истекла, запрашиваем новую...",
        "Link expired. Requesting another…",
        "A hivatkozás lejárt. Új igénylése…",
        "Enlace caducado. Solicitando otro…",
        "Lien expiré. Demande d’un nouveau lien…"
    ),
    SignInNotConfirmedTryAgain(
        "МЭШ ещё не подтвердил вход. Попробуйте ещё раз.",
        "Sign-in not confirmed. Try again.",
        "A belépés nincs jóváhagyva. Próbálja újra.",
        "Acceso sin confirmar. Inténtalo de nuevo.",
        "Connexion non confirmée. Réessayez."
    ),
    EnterTheCodeEmailedByMesh(
        "Нужен код из письма МЭШ",
        "Enter the code emailed by MESH",
        "Adja meg a MESH e-mailben küldött kódját",
        "Introduce el código del correo de MESH",
        "Saisissez le code envoyé par MESH"
    ),
    CodeEntryCancelled(
        "Ввод кода отменён",
        "Code entry cancelled",
        "Kódbevitel megszakítva",
        "Introducción del código cancelada",
        "Saisie du code annulée"
    ),
    BrowserTrustWasRejected(
        "МЭШ не принял подтверждение «доверять браузеру»",
        "Browser trust was rejected",
        "A böngésző megbízhatóságának igazolása sikertelen",
        "Se rechazó la confianza en el navegador",
        "L’autorisation du navigateur a échoué"
    ),
    AuthorisingBrowser(
        "Подтверждаем доверие браузеру...",
        "Authorising browser…",
        "Böngésző engedélyezése…",
        "Autorizando navegador…",
        "Autorisation du navigateur…"
    ),
    NoTokenReceivedFromSchoolMosRu(
        "school.mos.ru не выдал токен",
        "No token received from school.mos.ru",
        "Nem érkezett token a school.mos.ru oldalról",
        "No se recibió el token de school.mos.ru",
        "Aucun jeton reçu de school.mos.ru"
    ),
    UnexpectedMeshPage(
        "Неожиданная страница МЭШ: %s",
        "Unexpected MESH page: %s",
        "Váratlan MESH-oldal: %s",
        "Página inesperada de MESH: %s",
        "Page MESH inattendue : %s"
    ),
    CouldNotCompleteQrSignIn(
        "Не удалось завершить вход по QR",
        "Could not complete QR sign-in",
        "Nem sikerült befejezni a QR-belépést",
        "No se pudo completar el acceso QR",
        "Impossible de terminer la connexion QR"
    ),
    PreparingQrSession(
        "Готовим QR-сессию...",
        "Preparing QR session…",
        "QR-munkamenet előkészítése…",
        "Preparando sesión QR…",
        "Préparation de la session QR…"
    ),
    EnterYourEmailCode(
        "Введите код из письма МЭШ",
        "Enter your email code",
        "Adja meg az e-mailben kapott kódot",
        "Introduce el código del correo",
        "Saisissez le code reçu par e-mail"
    ),
    QrSignInFailed(
        "Не удалось выполнить QR-вход",
        "QR sign-in failed",
        "Sikertelen QR-belépés",
        "Falló el acceso QR",
        "Échec de la connexion QR"
    ),
    RestoringSavedSession(
        "Восстанавливаем сессию по сохранённым кукам...",
        "Restoring saved session…",
        "Mentett munkamenet visszaállítása…",
        "Restaurando la sesión guardada…",
        "Restauration de la session enregistrée…"
    ),
    SessionExpiredSignInByQr(
        "Сохранённая сессия истекла — войдите по QR.",
        "Session expired. Sign in by QR.",
        "A munkamenet lejárt. Lépjen be QR-kóddal.",
        "La sesión ha caducado. Accede con QR.",
        "Session expirée. Connectez-vous par QR."
    ),
    CouldNotRestoreSessionSignInByQr(
        "Не удалось восстановить сессию — войдите по QR.",
        "Could not restore session. Sign in by QR.",
        "A munkamenet nem állítható vissza. Lépjen be QR-kóddal.",
        "No se pudo restaurar la sesión. Accede con QR.",
        "Restauration impossible. Connectez-vous par QR."
    ),
    SignInWithAQrLink(
        "Вход по QR-ссылке",
        "Sign in with a QR link",
        "Belépés QR-hivatkozással",
        "Acceder con enlace QR",
        "Connexion par lien QR"
    ),
    QrSignInDescription(
        "Отсканируйте QR-код телефоном и подтвердите вход в МЭШ. На этом устройстве можно открыть одноразовую ссылку.",
        "Scan the QR code with your phone and confirm in MESH. You can also open the one-time link on this device.",
        "Olvassa be a QR-kódot a telefonjával, és erősítse meg a belépést a MESH-ben. Az egyszeri hivatkozás ezen az eszközön is megnyitható.",
        "Escanea el código QR con tu teléfono y confirma en MESH. También puedes abrir el enlace de un solo uso en este dispositivo.",
        "Scannez le QR code avec votre téléphone et confirmez dans MESH. Le lien à usage unique peut aussi être ouvert sur cet appareil."
    ),
    SignInInBrowserAndReturn(
        "Войдите через браузер и вернитесь в приложение — вход завершится автоматически.",
        "Sign in through the browser and return to the app; sign-in will finish automatically.",
        "Jelentkezzen be a böngészőben, majd térjen vissza az alkalmazásba — a belépés automatikusan befejeződik.",
        "Inicia sesión en el navegador y vuelve a la aplicación; el acceso terminará automáticamente.",
        "Connectez-vous dans le navigateur puis revenez dans l’application ; la connexion se terminera automatiquement."
    ),
    QrBrowserOpensIn(
        "Браузер откроется через %d с…",
        "The browser will open in %d s…",
        "A böngésző %d másodperc múlva nyílik meg…",
        "El navegador se abrirá en %d s…",
        "Le navigateur s’ouvrira dans %d s…"
    ),
    BigQrSignInButton(
        "Войти по QR-ссылке",
        "Sign in with a QR link",
        "Belépés QR-hivatkozással",
        "Acceder con enlace QR",
        "Se connecter par lien QR"
    ),
    RestoringSession(
        "Восстанавливаем сессию...",
        "Restoring session…",
        "Munkamenet visszaállítása…",
        "Restaurando sesión…",
        "Restauration de la session…"
    ),
    WaitingForConfirmation(
        "Ожидание подтверждения...",
        "Waiting for confirmation…",
        "Várakozás a jóváhagyásra…",
        "Esperando confirmación…",
        "En attente de confirmation…"
    ),
    GetLink(
        "Получить ссылку",
        "Get link",
        "Hivatkozás kérése",
        "Obtener enlace",
        "Obtenir un lien"
    ),
    OpenLink(
        "Открыть ссылку",
        "Open link",
        "Hivatkozás megnyitása",
        "Abrir enlace",
        "Ouvrir le lien"
    ),
    CancelQrSignIn(
        "Отменить QR-вход",
        "Cancel QR sign-in",
        "QR-belépés megszakítása",
        "Cancelar acceso QR",
        "Annuler la connexion QR"
    ),
    EmailCode(
        "Код из письма",
        "Email code",
        "E-mailben kapott kód",
        "Código del correo",
        "Code reçu par e-mail"
    ),
    Confirm(
        "Подтвердить",
        "Confirm",
        "Megerősítés",
        "Confirmar",
        "Confirmer"
    ),
    NoStudentInThisProfileSignInAgain(
        "В профиле МЭШ не найден ученик. Войдите заново.",
        "No student in this profile. Sign in again.",
        "Nincs tanuló a profilban. Jelentkezzen be újra.",
        "Este perfil no contiene alumnos. Vuelve a acceder.",
        "Aucun élève dans ce profil. Reconnectez-vous."
    ),
    NoStudentFoundSignInAsAParent(
        "В профиле МЭШ не найден ученик. Проверьте, что вы вошли как родитель.",
        "No student found. Sign in as a parent.",
        "Nem található tanuló. Jelentkezzen be szülőként.",
        "No se encontró ningún alumno. Accede como progenitor.",
        "Aucun élève trouvé. Connectez-vous comme parent."
    ),
    CouldNotLoadProfile(
        "Не удалось загрузить профиль",
        "Could not load profile",
        "A profil betöltése sikertelen",
        "No se pudo cargar el perfil",
        "Impossible de charger le profil"
    ),
    LoadingMeshProfile(
        "Загружаем профиль МЭШ…",
        "Loading MESH profile…",
        "MESH-profil betöltése…",
        "Cargando perfil de MESH…",
        "Chargement du profil MESH…"
    ),
    CouldNotOpenProfile(
        "Не удалось открыть профиль",
        "Could not open profile",
        "A profil nem nyitható meg",
        "No se pudo abrir el perfil",
        "Impossible d’ouvrir le profil"
    ),
    SignInAgain(
        "Войти заново",
        "Sign in again",
        "Újbóli bejelentkezés",
        "Volver a acceder",
        "Se reconnecter"
    ),
    CannotReachSchoolMosRuCheckYourConnection(
        "Нет связи с school.mos.ru. Проверьте интернет и попробуйте ещё раз.",
        "Cannot reach school.mos.ru. Check your connection and retry.",
        "A school.mos.ru nem érhető el. Ellenőrizze a kapcsolatot, majd próbálja újra.",
        "No se puede conectar con school.mos.ru. Comprueba la conexión y reintenta.",
        "Connexion à school.mos.ru impossible. Vérifiez le réseau et réessayez."
    ),
    MeshTimedOutTryAgain(
        "Сервер МЭШ не ответил вовремя. Попробуйте ещё раз.",
        "MESH timed out. Try again.",
        "A MESH nem válaszolt időben. Próbálja újra.",
        "MESH tardó demasiado. Inténtalo de nuevo.",
        "Le délai de réponse de MESH a expiré. Réessayez."
    ),
    InvalidOrExpiredTokenSignInAgain(
        "Токен недействителен или истёк. Выполните вход в МЭШ заново.",
        "Invalid or expired token. Sign in again.",
        "Érvénytelen vagy lejárt token. Jelentkezzen be újra.",
        "Token no válido o caducado. Vuelve a acceder.",
        "Jeton invalide ou expiré. Reconnectez-vous."
    ),
    AccessDeniedTrySigningInAsAParent(
        "Нет доступа к данным (403). Возможно, нужен вход под ролью родителя.",
        "Access denied (403). Try signing in as a parent.",
        "Hozzáférés megtagadva (403). Próbáljon szülőként belépni.",
        "Acceso denegado (403). Intenta acceder como progenitor.",
        "Accès refusé (403). Essayez un compte parent."
    ),
    UnavailableInYourRegion(
        "Метод недоступен для вашего региона (404).",
        "Unavailable in your region (404).",
        "A régiójában nem érhető el (404).",
        "No disponible en tu región (404).",
        "Indisponible dans votre région (404)."
    ),
    InvalidMeshTokenFormat(
        "Значение не похоже на токен МЭШ.",
        "Invalid MESH token format.",
        "Érvénytelen MESH-tokenformátum.",
        "Formato de token MESH no válido.",
        "Format de jeton MESH invalide."
    ),
    UnexpectedMeshResponseTrySigningInAgain(
        "МЭШ вернул неожиданный ответ. Возможно, требуется повторный вход.",
        "Unexpected MESH response. Try signing in again.",
        "Váratlan MESH-válasz. Jelentkezzen be újra.",
        "Respuesta inesperada de MESH. Vuelve a acceder.",
        "Réponse MESH inattendue. Reconnectez-vous."
    ),
    MeshServerErrorTryLater(
        "Ошибка сервера МЭШ (%s). Попробуйте позже.",
        "MESH server error (%s). Try later.",
        "MESH-kiszolgálóhiba (%s). Próbálja később.",
        "Error del servidor MESH (%s). Inténtalo más tarde.",
        "Erreur du serveur MESH (%s). Réessayez plus tard."
    ),
    UnknownError(
        "Неизвестная ошибка",
        "Unknown error",
        "Ismeretlen hiba",
        "Error desconocido",
        "Erreur inconnue"
    ),
    Period(
        "Период",
        "Period",
        "Időszak",
        "Periodo",
        "Période"
    ),
    Room(
        "каб. %s",
        "room %s",
        "%s. terem",
        "aula %s",
        "salle %s"
    ),
    StudentLabel(
        "Ученик ",
        "Student ",
        "Tanuló ",
        "Alumno ",
        "Élève "
    ),
    CouldNotCreateRequest(
        "Не удалось создать запрос: %s",
        "Could not create request: %s",
        "A kérés létrehozása sikertelen: %s",
        "No se pudo crear la solicitud: %s",
        "Impossible de créer la requête : %s"
    ),
    MeshRequestTimedOut(
        "Таймаут запроса к МЭШ",
        "MESH request timed out",
        "A MESH-kérés időtúllépése",
        "Se agotó el tiempo de la solicitud MESH",
        "Délai de la requête MESH dépassé"
    ),
    CannotReachSchoolMosRu(
        "Нет связи с school.mos.ru",
        "Cannot reach school.mos.ru",
        "A school.mos.ru nem érhető el",
        "Sin conexión con school.mos.ru",
        "Connexion à school.mos.ru impossible"
    ),
    NetworkError(
        "Ошибка сети: %s",
        "Network error: %s",
        "Hálózati hiba: %s",
        "Error de red: %s",
        "Erreur réseau : %s"
    ),
    TokenExpiredAndCouldNotBeRenewed(
        "Токен истёк, обновить не удалось",
        "Token expired and could not be renewed",
        "A lejárt token nem újítható meg",
        "El token caducó y no se pudo renovar",
        "Le jeton expiré n’a pas pu être renouvelé"
    ),
    Unauthorised(
        "Не авторизован (401)",
        "Unauthorised (401)",
        "Nincs bejelentkezve (401)",
        "Sin autorización (401)",
        "Non authentifié (401)"
    ),
    AccessDenied(
        "Доступ запрещён (403)",
        "Access denied (403)",
        "Hozzáférés megtagadva (403)",
        "Acceso denegado (403)",
        "Accès refusé (403)"
    ),
    MethodNotFound(
        "Метод не найден (404): %s",
        "Method not found (404): %s",
        "A metódus nem található (404): %s",
        "Método no encontrado (404): %s",
        "Méthode introuvable (404) : %s"
    ),
    MeshErrorHttp(
        "Ошибка МЭШ: HTTP %s",
        "MESH error: HTTP %s",
        "MESH-hiba: HTTP %s",
        "Error de MESH: HTTP %s",
        "Erreur MESH : HTTP %s"
    ),
    InvalidResponseFromMesh(
        "Не удалось разобрать ответ МЭШ",
        "Invalid response from MESH",
        "Érvénytelen MESH-válasz",
        "Respuesta de MESH no válida",
        "Réponse MESH invalide"
    ),
    RequestFailed(
        "Запрос не выполнен: %s",
        "Request failed: %s",
        "Sikertelen kérés: %s",
        "Solicitud fallida: %s",
        "Échec de la requête : %s"
    ),
    EmptyProfileResponse(
        "Пустой ответ профиля",
        "Empty profile response",
        "Üres profilválasz",
        "Respuesta de perfil vacía",
        "Réponse de profil vide"
    ),
    EmptyToken(
        "Пустой токен",
        "Empty token",
        "Üres token",
        "Token vacío",
        "Jeton vide"
    ),
    InvalidMeshToken(
        "Значение не похоже на токен МЭШ",
        "Invalid MESH token",
        "Érvénytelen MESH-token",
        "Token de MESH no válido",
        "Jeton MESH invalide"
    ),
    MissingHomework(
        "Не указано домашнее задание",
        "Missing homework",
        "Hiányzó házi feladat",
        "Falta la tarea",
        "Devoir manquant"
    ),
    CouldNotMarkHomeworkHttp(
        "Не удалось отметить ДЗ: HTTP %s",
        "Could not mark homework: HTTP %s",
        "A feladat jelölése sikertelen: HTTP %s",
        "No se pudo marcar la tarea: HTTP %s",
        "Impossible de marquer le devoir : HTTP %s"
    ),
    CouldNotMarkHomework(
        "Не удалось отметить ДЗ",
        "Could not mark homework",
        "A feladat jelölése sikertelen",
        "No se pudo marcar la tarea",
        "Impossible de marquer le devoir"
    ),
    MissingHomeworkMaterial(
        "Не указан материал домашнего задания",
        "Missing homework material",
        "Hiányzó feladatanyag",
        "Falta el material de la tarea",
        "Document du devoir manquant"
    ),
    CouldNotOpenMaterialHttp(
        "Не удалось открыть материал (HTTP %s)",
        "Could not open material (HTTP %s)",
        "A tananyag nem nyitható meg (HTTP %s)",
        "No se pudo abrir el material (HTTP %s)",
        "Impossible d’ouvrir le document (HTTP %s)"
    ),
    NoMaterialLinkReceived(
        "МЭШ не вернул ссылку на материал",
        "No material link received",
        "Nem érkezett hivatkozás a tananyaghoz",
        "No se recibió el enlace al material",
        "Aucun lien vers le document"
    ),
    CouldNotOpenMaterial(
        "Не удалось открыть материал",
        "Could not open material",
        "A tananyag nem nyitható meg",
        "No se pudo abrir el material",
        "Impossible d’ouvrir le document"
    ),
    CdzSelfWork(
        "Самостоятельная работа",
        "Independent work",
        "Önálló munka",
        "Trabajo independiente",
        "Travail autonome"
    ),
    CdzTask(
        "Задание",
        "Task",
        "Feladat",
        "Tarea",
        "Tâche"
    ),
    CdzThematicTest(
        "Тематический тест",
        "Topic test",
        "Témazáró teszt",
        "Prueba temática",
        "Test thématique"
    ),
    CdzNotCompleted(
        "Не выполнено",
        "Not completed",
        "Nincs teljesítve",
        "No completado",
        "Non terminé"
    ),
    CdzInProgress(
        "Начато, не завершено",
        "Started, not finished",
        "Elkezdve, nincs befejezve",
        "Iniciado, sin terminar",
        "Commencé, non terminé"
    ),
    CdzCompleted(
        "Выполнено",
        "Completed",
        "Teljesítve",
        "Completado",
        "Terminé"
    ),
    CdzCompletedAt(
        "Выполнено %1\$s в %2\$s",
        "Completed %1\$s at %2\$s",
        "Teljesítve: %1\$s, %2\$s",
        "Completado el %1\$s a las %2\$s",
        "Terminé le %1\$s à %2\$s"
    ),
    CdzInDuration(
        "за %s",
        "in %s",
        "%s alatt",
        "en %s",
        "en %s"
    ),
    CdzScore(
        "%1\$s/%2\$s баллов",
        "%1\$s/%2\$s points",
        "%1\$s/%2\$s pont",
        "%1\$s/%2\$s puntos",
        "%1\$s/%2\$s points"
    ),
    CdzScoreOnly(
        "%s баллов",
        "%s points",
        "%s pont",
        "%s puntos",
        "%s points"
    ),
    CdzResult(
        "Результат",
        "Result",
        "Eredmény",
        "Resultado",
        "Résultat"
    ),
    CdzStatusLoading(
        "Проверяем выполнение…",
        "Checking completion…",
        "Teljesítés ellenőrzése…",
        "Comprobando finalización…",
        "Vérification de l’état…"
    ),
    CdzStatusFailed(
        "Статус недоступен",
        "Status unavailable",
        "Állapot nem elérhető",
        "Estado no disponible",
        "Statut indisponible"
    ),
    CdzProgress(
        "ЦДЗ: %1\$d из %2\$d выполнено",
        "Digital homework: %1\$d of %2\$d done",
        "Digitális házi: %1\$d / %2\$d kész",
        "Tareas digitales: %1\$d de %2\$d completadas",
        "Devoirs numériques : %1\$d sur %2\$d effectués"
    ),
    CdzOpenInBrowser(
        "Браузер",
        "Browser",
        "Böngésző",
        "Navegador",
        "Navigateur"
    ),
    CdzBrowser(
        "Браузер",
        "Browser",
        "Böngésző",
        "Navegador",
        "Navigateur"
    ),
    CdzWatch(
        "Смотреть",
        "Watch",
        "Megnézés",
        "Ver",
        "Regarder"
    ),
    DurationHours(
        "%d ч",
        "%d h",
        "%d ó",
        "%d h",
        "%d h"
    ),
    DurationMinutes(
        "%d м",
        "%d min",
        "%d p",
        "%d min",
        "%d min"
    ),
    DurationSeconds(
        "%d с",
        "%d s",
        "%d mp",
        "%d s",
        "%d s"
    ),
    SelectAStudentToViewMeals(
        "Не указан ученик для раздела питания",
        "Select a student to view meals",
        "Válasszon tanulót az étkezésekhez",
        "Selecciona un alumno para ver sus comidas",
        "Sélectionnez un élève pour voir ses repas"
    ),
    UnknownStudent(
        "Неизвестный ученик",
        "Unknown student",
        "Ismeretlen tanuló",
        "Alumno desconocido",
        "Élève inconnu"
    ),
    EmptyProfile(
        "Пустой профиль",
        "Empty profile",
        "Üres profil",
        "Perfil vacío",
        "Profil vide"
    ),
    DemoModeLocalData(
        "демо-режим (локальные данные)",
        "Demo mode (local data)",
        "Demó mód (helyi adatok)",
        "Modo de demostración (datos locales)",
        "Mode démo (données locales)"
    ),
    StudentNotFound(
        "Ученик не найден",
        "Student not found",
        "Tanuló nem található",
        "Alumno no encontrado",
        "Élève introuvable"
    ),
    NoStudentSelected(
        "Не выбран ученик",
        "No student selected",
        "Nincs kiválasztva tanuló",
        "Ningún alumno seleccionado",
        "Aucun élève sélectionné"
    ),
    UnknownMethod(
        "Неизвестный метод: %s",
        "Unknown method: %s",
        "Ismeretlen metódus: %s",
        "Método desconocido: %s",
        "Méthode inconnue : %s"
    ),
    Moskvenok(
        "Москвёнок",
        "Moskvenok",
        "Moskvenok",
        "Moskvenok",
        "Moskvenok"
    ),
    EnableMoskvenok(
        "Включить Москвёнок",
        "Enable Moskvenok",
        "Moskvenok engedélyezése",
        "Activar Moskvenok",
        "Activer Moskvenok"
    ),
    MoskvenokAbout(
        "Карта «Москвёнок» — баланс школьных документов и QR-код для прохода в школу.",
        "The Moskvenok card — school document balance and a QR code for entering the school.",
        "A Moskvenok kártya — iskolai dokumentumegyenleg és QR-kód az iskolába jutáshoz.",
        "La tarjeta Moskvenok: saldo de documentos escolares y un código QR para entrar en el colegio.",
        "La carte Moskvenok : solde des documents scolaires et un code QR pour entrer à l’école."
    ),
    MoskvenokLoading(
        "Загружаем Москвёнок…",
        "Loading Moskvenok…",
        "Moskvenok betöltése…",
        "Cargando Moskvenok…",
        "Chargement de Moskvenok…"
    ),
    MoskvenokProcessing(
        "Идёт обработка документов…",
        "Processing documents…",
        "A dokumentumok feldolgozása…",
        "Procesando documentos…",
        "Traitement des documents…"
    ),
    MoskvenokRetryEnable(
        "Повторить включение",
        "Retry enabling",
        "Engedélyezés újra",
        "Reintentar activación",
        "Réessayer l’activation"
    ),
    MoskvenokQrExpired(
        "Код устарел",
        "Code expired",
        "Kód lejárt",
        "Código caducado",
        "Code expiré"
    ),
    MoskvenokRefreshQr(
        "Обновить QR-код",
        "Refresh QR code",
        "QR-kód frissítése",
        "Actualizar el código QR",
        "Actualiser le code QR"
    ),
    MoskvenokValidFor(
        "Действует ещё %s",
        "Valid for %s more",
        "Még %s érvényes",
        "Válido otros %s",
        "Valable encore %s"
    ),
    MoskvenokNoSession(
        "Сессия «Моя ID» не получена. Войдите через QR или school.mos.ru и откройте экран заново.",
        "The My ID session was not obtained. Sign in via QR or school.mos.ru and reopen this screen.",
        "A „My ID” munkamenet nem szerzett be. Jelentkezzen be QR-n vagy a school.mos.ru oldalon, majd nyissa meg újra ezt a képernyőt.",
        "No se obtuvo la sesión de «My ID». Inicie sesión con el QR o en school.mos.ru y vuelva a abrir esta pantalla.",
        "La session «My ID » n’a pas été obtenue. Connectez-vous via QR ou school.mos.ru, puis rouvrez cet écran."
    ),
    MoskvenokError(
        "Не удалось загрузить Москвёнок. Попробуйте позже.",
        "Could not load Moskvenok. Try again later.",
        "A Moskvenok nem tölthető be. Próbálja újra később.",
        "No se pudo cargar Moskvenok. Inténtelo más tarde.",
        "Impossible de charger Moskvenok. Réessayez plus tard."
    ),
    MoskvenokEnableFailed(
        "Карта не включилась. Обновите экран или повторите попытку.",
        "The card was not enabled. Refresh the screen or try again.",
        "A kártya nem kapcsolt be. Frissítse a képernyőt, vagy próbálja újra.",
        "La tarjeta no se activó. Actualice la pantalla o inténtelo de nuevo.",
        "La carte n’a pas été activée. Actualisez l’écran ou réessayez."
    ),
    MoskvenokLog(
        "Журнал приложения",
        "Application log",
        "Alkalmazásnapló",
        "Registro de la aplicación",
        "Journal de l’application"
    ),
    MoskvenokLogHint(
        "Запросы, ответы, ошибки и события приложения.",
        "Requests, responses, errors and app events.",
        "Kérések, válaszok, hibák és alkalmazásesemények.",
        "Solicitudes, respuestas, errores y eventos de la aplicación.",
        "Requêtes, réponses, erreurs et événements de l’application."
    ),
    ShowMoskvenokLog(
        "Показать лог",
        "Show log",
        "Napló megjelenítése",
        "Ver registro",
        "Afficher le journal"
    ),
    ClearMoskvenokLog(
        "Очистить лог",
        "Clear log",
        "Napló törlése",
        "Borrar registro",
        "Effacer le journal"
    ),
    CopyMoskvenokLog(
        "Копировать лог",
        "Copy log",
        "Napló másolása",
        "Copiar registro",
        "Copier le journal"
    ),
    MoskvenokLogEmpty(
        "Журнал пуст. Включите переключатель и повторите действие.",
        "The log is empty. Turn on the toggle and repeat an action.",
        "A napló üres. Kapcsolja be a kapcsolót, és ismételjen meg egy műveletet.",
        "El registro está vacío. Active el interruptor y repita una acción.",
        "Le journal est vide. Activez l’interrupteur et répétez une action."
    ),
    Attendance(
        "Посещаемость",
        "Attendance",
        "Jelenlét",
        "Asistencia",
        "Présence"
    ),
    Absences(
        "Пропуски",
        "Absences",
        "Hiányzások",
        "Ausencias",
        "Absences"
    ),
    Visits(
        "Проходы",
        "Entries",
        "Belépések",
        "Accesos",
        "Passages"
    ),
    Entry(
        "Вход",
        "Entry",
        "Belépés",
        "Entrada",
        "Entrée"
    ),
    Exit(
        "Выход",
        "Exit",
        "Kilépés",
        "Salida",
        "Sortie"
    ),
    StillInside(
        "ещё в школе",
        "still at school",
        "még az iskolában",
        "aún en la escuela",
        "encore à l’école"
    ),
    NoAttendanceForWeek(
        "За эту неделю нет пропусков",
        "No absences this week",
        "Ezen a héten nincs hiányzás",
        "No hay ausencias esta semana",
        "Aucune absence cette semaine"
    ),
    SelectAStudentToViewAttendance(
        "Выберите ученика, чтобы открыть посещаемость",
        "Select a student to view attendance",
        "Válasszon tanulót a jelenlét megtekintéséhez",
        "Seleccione un alumno para ver la asistencia",
        "Sélectionnez un élève pour voir la présence"
    ),
    More(
        "Ещё",
        "More",
        "Több",
        "Más",
        "Plus"
    ),
    EditTabs(
        "Редактировать",
        "Edit",
        "Szerkesztés",
        "Editar",
        "Modifier"
    ),
    Done(
        "Готово",
        "Done",
        "Kész",
        "Listo",
        "Terminé"
    ),
    OnBar(
        "На панели",
        "On the bar",
        "A sávon",
        "En la barra",
        "Sur la barre"
    ),
    InMore(
        "В «Ещё»",
        "In «More»",
        "A «Továbbiak»",
        "En «Más»",
        "Dans «Plus»"
    ),
    DragHint(
        "Перетащите, чтобы изменить порядок",
        "Drag to reorder",
        "Húzza az átrendezéshez",
        "Arrastre para reordenar",
        "Glissez pour réorganiser"
    ),
    Save(
        "Сохранить",
        "Save",
        "Mentés",
        "Guardar",
        "Enregistrer"
    ),
    Refresh(
        "Обновить",
        "Refresh",
        "Frissítés",
        "Actualizar",
        "Actualiser"
    ),
    Reason(
        "Причина",
        "Reason",
        "Ok",
        "Motivo",
        "Raison"
    ),
    WidgetNoData(
        "Нет данных. Откройте MESHFOSS, чтобы обновить виджет.",
        "No data. Open MESHFOSS to refresh the widget.",
        "Nincs adat. Nyissa meg a MESHFOSS-t a widget frissítéséhez.",
        "Sin datos. Abra MESHFOSS para actualizar el widget.",
        "Aucune donnée. Ouvrez MESHFOSS pour actualiser le widget."
    ),
    WidgetLessons(
        "Уроков: %d",
        "Lessons: %d",
        "Tanórák: %d",
        "Clases: %d",
        "Cours : %d"
    ),
    WidgetHomework(
        "ДЗ: %d",
        "Homework: %d",
        "Házi: %d",
        "Tareas: %d",
        "Devoirs : %d"
    ),
    QrLinkCodeHint(
        "QR-код этой ссылки",
        "QR code for this link",
        "A hivás QR-kódja",
        "Código QR de este enlace",
        "Code QR de ce lien"
    ),
    WidgetAtLesson(
        "Сейчас урок",
        "Lesson now",
        "Óra most",
        "Clase ahora",
        "Cours en cours"
    ),
    WidgetNextLesson(
        "Следующий урок",
        "Next lesson",
        "Következő óra",
        "Siguiente clase",
        "Prochain cours"
    ),
    WidgetLessonsOver(
        "Уроков больше нет",
        "No more lessons",
        "Nincs több óra",
        "No hay más clases",
        "Plus de cours"
    ),
    WidgetUntilEnd(
        "До конца: %s",
        "Until end: %s",
        "Végéig: %s",
        "Hasta el final: %s",
        "Jusqu’à la fin : %s"
    ),
    WidgetUntilStart(
        "До начала: %s",
        "Until start: %s",
        "Kezdetig: %s",
        "Hasta el inicio: %s",
        "Jusqu’au début : %s"
    ),
    WidgetNextAt(
        "Далее в %s — %s",
        "Next at %s — %s",
        "Következő %s — %s",
        "Siguiente a las %s — %s",
        "Suivant à %s — %s"
    ),
    WidgetMoreLessons(
        "И ещё: %d",
        "And %d more",
        "És még %d",
        "Y %d más",
        "Et %d de plus"
    ),
    WidgetNoHomework(
        "Невыполненного ДЗ нет",
        "No pending homework",
        "Nincs elvégzetlen házi",
        "No hay tareas pendientes",
        "Aucun devoir en attente"
    ),
    WidgetMoreHomework(
        "И ещё: %d",
        "And %d more",
        "És még %d",
        "Y %d más",
        "Et %d de plus"
    ),
    CdzAttemptLoading(
        "Проверяем попытки на сервере…",
        "Checking attempts on the server…",
        "Próbálkozások ellenőrzése…",
        "Comprobando intentos…",
        "Vérification des tentatives…"
    ),
    CdzNativeError(
        "Не удалось открыть ЦДЗ нативно. Откройте его в браузере.",
        "Could not open the digital homework natively. Open it in the browser.",
        "Nem sikerült natívan megnyitni a digitális házit. Nyissa meg a böngészőben.",
        "No se pudo abrir la tarea digital de forma nativa. Ábrala en el navegador.",
        "Impossible d’ouvrir le devoir numérique nativement. Ouvrez-le dans le navigateur."
    ),
    CdzResultDone(
        "Ответы отправлены. Результат появится в дневнике.",
        "Answers submitted. The result will appear in the diary.",
        "A válaszok elküldve. Az eredmény a naplóban jelenik meg.",
        "Respuestas enviadas. El resultado aparecerá en el diario.",
        "Réponses envoyées. Le résultat apparaîtra dans le carnet."
    ),
    CdzAttemptNumber(
        "Попытка №%1\$d",
        "Attempt #%1\$d",
        "%1\$d. próbálkozás",
        "Intento n.º %1\$d",
        "Tentative n°%1\$d"
    ),
    CdzCorrect(
        "Верно",
        "Correct",
        "Helyes",
        "Correcto",
        "Correct"
    ),
    CdzPartiallyCorrect(
        "Частично верно",
        "Partially correct",
        "Részben helyes",
        "Parcialmente correcto",
        "Partiellement correct"
    ),
    CdzIncorrect(
        "Неверно",
        "Incorrect",
        "Helytelen",
        "Incorrecto",
        "Incorrect"
    ),
    CdzMissed(
        "Пропущено",
        "Missed",
        "Kihagyva",
        "Omitido",
        "Manqué"
    ),
    CdzNoAnswer(
        "Нет ответа",
        "No answer",
        "Nincs válasz",
        "Sin respuesta",
        "Sans réponse"
    ),
    Option(
        "Вариант",
        "Option",
        "Opció",
        "Opción",
        "Option"
    ),
    YourAnswer(
        "Ваш ответ",
        "Your answer",
        "Az Ön válasza",
        "Su respuesta",
        "Votre réponse"
    ),
    Undo(
        "Отменить",
        "Undo",
        "Visszavonás",
        "Deshacer",
        "Annuler"
    ),
    Clear(
        "Очистить",
        "Clear",
        "Törlés",
        "Borrar",
        "Effacer"
    ),
    CdzRemoveLink(
        "Удалить связь",
        "Remove link",
        "Kapcsolat törlése",
        "Eliminar enlace",
        "Supprimer le lien"
    ),
    CdzMatchEmpty(
        "В этом задании нет вариантов для сопоставления.",
        "This task has no matching options.",
        "Ehhez a feladathoz nincsenek párosítható elemek.",
        "Esta tarea no tiene opciones para emparejar.",
        "Cette tâche n’a pas d’éléments à associer."
    ),
    CdzGroup(
        "Группа %1\$d",
        "Group %1\$d",
        "%1\$d. csoport",
        "Grupo %1\$d",
        "Groupe %1\$d"
    ),
    CdzUnsupportedType(
        "Тип «%1\$s» пока не поддерживается полностью. Можно ввести ответ текстом.",
        "The “%1\$s” type is not fully supported yet. You can enter the answer as text.",
        "A(z) „%1\$s” típus még nem teljesen támogatott. A válasz szövegként megadható.",
        "El tipo «%1\$s» aún no es compatible por completo. Puede escribir la respuesta.",
        "Le type « %1\$s » n’est pas encore entièrement pris en charge. Vous pouvez saisir la réponse."
    ),
    CdzChoose(
        "Выберите",
        "Choose",
        "Válasszon",
        "Elija",
        "Choisir"
    ),
    CdzSelectedPositions(
        "Выбранные позиции: %1\$s",
        "Selected positions: %1\$s",
        "Kiválasztott pozíciók: %1\$s",
        "Posiciones seleccionadas: %1\$s",
        "Positions sélectionnées : %1\$s"
    ),
    CdzAnswersInText(
        "Ответы отмечены в тексте задания",
        "Answers are marked in the task text",
        "A válaszok a feladat szövegében vannak jelölve",
        "Las respuestas están marcadas en el texto de la tarea",
        "Les réponses sont indiquées dans le texte de la tâche"
    ),
    CdzCorrectAnswer(
        "Правильный ответ",
        "Correct answer",
        "Helyes válasz",
        "Respuesta correcta",
        "Bonne réponse"
    ),
    CdzCorrectAnswerHidden(
        "Сервер не раскрывает правильный ответ для этой попытки.",
        "The server does not reveal the correct answer for this attempt.",
        "A szerver nem fedi fel a helyes választ ehhez a próbálkozáshoz.",
        "El servidor no revela la respuesta correcta de este intento.",
        "Le serveur ne révèle pas la bonne réponse pour cette tentative."
    ),
    CdzAwaitingReview(
        "На проверке",
        "Awaiting review",
        "Ellenőrzésre vár",
        "En revisión",
        "En attente de vérification"
    ),
    CdzAwaitingReviewScore(
        "— / %1\$d",
        "— / %1\$d",
        "— / %1\$d",
        "— / %1\$d",
        "— / %1\$d"
    ),
    CdzAnswerUnavailable(
        "Ответ недоступен",
        "Answer unavailable",
        "A válasz nem érhető el",
        "Respuesta no disponible",
        "Réponse indisponible"
    ),
    CdzVideoUnavailable(
        "Видео недоступно",
        "Video is unavailable",
        "A videó nem érhető el",
        "El vídeo no está disponible",
        "La vidéo n’est pas disponible"
    ),
    CdzVideoSubtitles(
        "Есть субтитры",
        "Subtitles available",
        "Feliratok elérhetők",
        "Hay subtítulos",
        "Sous-titres disponibles"
    ),
    CdzFullscreen(
        "На весь экран",
        "Full screen",
        "Teljes képernyő",
        "Pantalla completa",
        "Plein écran"
    ),
    CdzDownloadStarted(
        "Скачивание в «Загрузки»",
        "Downloading to Downloads",
        "Letöltés a Letöltések mappába",
        "Descargando en Descargas",
        "Téléchargement dans Téléchargements"
    ),
    CdzDownloadFailed(
        "Не удалось начать скачивание",
        "Could not start the download",
        "Nem sikerült elindítani a letöltést",
        "No se pudo iniciar la descarga",
        "Impossible de démarrer le téléchargement"
    ),
    WidgetUpdated(
        "Обновлено %s",
        "Updated %s",
        "Frissítve: %s",
        "Actualizado %s",
        "Actualisé %s"
    ),
    Olympiads(
        "Олимпиады",
        "Olympiads",
        "Olimpiák",
        "Olimpiadas",
        "Olympiades"
    ),
    MyOlympiads(
        "Мои олимпиады",
        "My olympiads",
        "Saját olimpiáim",
        "Mis olimpiadas",
        "Mes olympiades"
    ),
    AllOlympiads(
        "Все олимпиады",
        "All olympiads",
        "Minden olimpia",
        "Todas las olimpiadas",
        "Toutes les olympiades"
    ),
    OlympiadSearchHint(
        "Название олимпиады",
        "Olympiad name",
        "Olimpia neve",
        "Nombre de la olimpiada",
        "Nom de l’olympiade"
    ),
    OlympiadSearch(
        "Поиск",
        "Search",
        "Keresés",
        "Buscar",
        "Rechercher"
    ),
    OlympiadFilters(
        "Фильтры",
        "Filters",
        "Szűrők",
        "Filtros",
        "Filtres"
    ),
    OlympiadApply(
        "Применить",
        "Apply",
        "Alkalmaz",
        "Aplicar",
        "Appliquer"
    ),
    OlympiadReset(
        "Сбросить",
        "Reset",
        "Visszaállítás",
        "Restablecer",
        "Réinitialiser"
    ),
    OlympiadParallel(
        "Параллель",
        "Parallel",
        "Párhuzamos",
        "Paralelo",
        "Parallèle"
    ),
    OlympiadUpcoming(
        "Предстоящее",
        "Upcoming",
        "Közelgő",
        "Próxima",
        "À venir"
    ),
    OlympiadRunning(
        "Уже идёт",
        "In progress",
        "Folyamatban",
        "En curso",
        "En cours"
    ),
    OlympiadFinished(
        "Завершена",
        "Finished",
        "Befejezett",
        "Finalizada",
        "Terminée"
    ),
    OlympiadAbout(
        "Об олимпиаде",
        "About the olympiad",
        "Az olimpiáról",
        "Sobre la olimpiada",
        "À propos de l’olympiade"
    ),
    OlympiadResults(
        "Результаты",
        "Results",
        "Eredmények",
        "Resultados",
        "Résultats"
    ),
    OlympiadCommonInfo(
        "Общее условие",
        "General information",
        "Általános feltétel",
        "Información general",
        "Informations générales"
    ),
    ProgrammingDescription(
        "Условие",
        "Statement",
        "Feltétel",
        "Enunciado",
        "Énoncé"
    ),
    ProgrammingInstruction(
        "Инструкция",
        "Instruction",
        "Utasítás",
        "Instrucción",
        "Consigne"
    ),
    ProgrammingInput(
        "Входные данные",
        "Input",
        "Bemenet",
        "Entrada",
        "Entrée"
    ),
    ProgrammingOutput(
        "Выходные данные",
        "Output",
        "Kimenet",
        "Salida",
        "Sortie"
    ),
    ProgrammingExamples(
        "Примеры",
        "Examples",
        "Példák",
        "Ejemplos",
        "Exemples"
    ),
    ProgrammingExampleInput(
        "Ввод",
        "Input",
        "Bemenet",
        "Entrada",
        "Entrée"
    ),
    ProgrammingExampleOutput(
        "Вывод",
        "Output",
        "Kimenet",
        "Salida",
        "Sortie"
    ),
    ProgrammingSourceCode(
        "Решение",
        "Solution",
        "Megoldás",
        "Solución",
        "Solution"
    ),
    ProgrammingAnswer(
        "Ответ",
        "Answer",
        "Válasz",
        "Respuesta",
        "Réponse"
    ),
    ProgrammingTeacherComment(
        "Комментарий учителя",
        "Teacher comment",
        "Tanári megjegyzés",
        "Comentario del profesor",
        "Commentaire du professeur"
    ),
    ProgrammingTimeLimit(
        "Ограничение времени: %s",
        "Time limit: %s",
        "Időkorlát: %s",
        "Límite de tiempo: %s",
        "Limite de temps : %s"
    ),
    ProgrammingStatus(
        "Статус: %s",
        "Status: %s",
        "Állapot: %s",
        "Estado: %s",
        "Statut : %s"
    ),
    OlympiadMainInfo(
        "Основные сведения",
        "Main information",
        "Fő információ",
        "Información principal",
        "Informations principales"
    ),
    OlympiadAdditionalInfo(
        "Дополнительная информация",
        "Additional information",
        "További információ",
        "Información adicional",
        "Informations complémentaires"
    ),
    OlympiadDescription(
        "Описание",
        "Description",
        "Leírás",
        "Descripción",
        "Description"
    ),
    OlympiadTestContests(
        "Ссылки на пробные олимпиады",
        "Practice olympiad links",
        "Gyakorló olimpiák linkjei",
        "Enlaces a olimpiadas de práctica",
        "Liens vers les olympiades d’entraînement"
    ),
    OlympiadPreviousStages(
        "Связанные предыдущие этапы",
        "Related previous stages",
        "Kapcsolódó korábbi szakaszok",
        "Etapas anteriores relacionadas",
        "Étapes précédentes associées"
    ),
    OlympiadSubject(
        "Предмет",
        "Subject",
        "Tantárgy",
        "Materia",
        "Matière"
    ),
    OlympiadStage(
        "Этап",
        "Stage",
        "Szakasz",
        "Etapa",
        "Étape"
    ),
    OlympiadLevel(
        "Уровень",
        "Level",
        "Szint",
        "Nivel",
        "Niveau"
    ),
    OlympiadParticipationType(
        "Тип участия",
        "Participation type",
        "Részvétel típusa",
        "Tipo de participación",
        "Type de participation"
    ),
    OlympiadTeam(
        "Командное",
        "Team",
        "Csapatos",
        "En equipo",
        "Par équipe"
    ),
    OlympiadIndividual(
        "Индивидуальное",
        "Individual",
        "Egyéni",
        "Individual",
        "Individuel"
    ),
    OlympiadDates(
        "Сроки",
        "Dates",
        "Időpontok",
        "Fechas",
        "Dates"
    ),
    OlympiadNoResults(
        "Результатов пока нет",
        "No results yet",
        "Még nincsenek eredmények",
        "Aún no hay resultados",
        "Pas encore de résultats"
    ),
    OlympiadNotParticipated(
        "Вы не участвовали в олимпиаде",
        "You did not participate in the olympiad",
        "Nem vettél részt az olimpián",
        "No participaste en la olimpiada",
        "Vous n’avez pas participé à l’olympiade"
    ),
    OlympiadResultsAfterParticipation(
        "Результаты появятся после прохождения олимпиады",
        "Results will appear after you complete the olympiad",
        "Az eredmények az olimpia teljesítése után jelennek meg",
        "Los resultados aparecerán después de completar la olimpiada",
        "Les résultats apparaîtront après avoir terminé l’olympiade"
    ),
    OlympiadResultsPending(
        "Идёт проверка, результаты скоро появятся",
        "Results are being checked and will appear soon",
        "Az eredmények ellenőrzése folyamatban van, hamarosan megjelennek",
        "Los resultados se están revisando y aparecerán pronto",
        "Les résultats sont en cours de vérification et apparaîtront bientôt"
    ),
    OlympiadResultsNotLoaded(
        "Результаты ещё не загружены",
        "Results have not been uploaded yet",
        "Az eredmények még nincsenek feltöltve",
        "Los resultados aún no se han cargado",
        "Les résultats ne sont pas encore chargés"
    ),
    OlympiadCheckResults(
        "Проверить баллы",
        "Check scores",
        "Pontszámok ellenőrzése",
        "Comprobar puntuación",
        "Vérifier les scores"
    ),
    OlympiadScore(
        "Результат",
        "Score",
        "Eredmény",
        "Puntuación",
        "Score"
    ),
    OlympiadReward(
        "Награда",
        "Award",
        "Díj",
        "Premio",
        "Récompense"
    ),
    OlympiadParticipationStatus(
        "Статус участия",
        "Participation status",
        "Részvételi állapot",
        "Estado de participación",
        "Statut de participation"
    ),
    OlympiadStatus(
        "Статус",
        "Status",
        "Állapot",
        "Estado",
        "Statut"
    ),
    OlympiadPortfolio(
        "Публикация в портфолио",
        "Portfolio publication",
        "Portfólióban való közzététel",
        "Publicación en el portafolio",
        "Publication dans le portfolio"
    ),
    OlympiadPassed(
        "Верно",
        "Correct",
        "Helyes",
        "Correctas",
        "Correct"
    ),
    OlympiadPartial(
        "Частично верно",
        "Partially correct",
        "Részben helyes",
        "Parcialmente correctas",
        "Partiellement correct"
    ),
    OlympiadWrong(
        "Неверно",
        "Incorrect",
        "Helytelen",
        "Incorrectas",
        "Incorrect"
    ),
    OlympiadShowMore(
        "Показать ещё",
        "Show more",
        "Továbbiak",
        "Mostrar más",
        "Afficher plus"
    ),
    OlympiadEmpty(
        "Олимпиад не найдено",
        "No olympiads found",
        "Nem található olimpia",
        "No se encontraron olimpiadas",
        "Aucune olympiade trouvée"
    ),
    OlympiadRecommendation(
        "Рекомендация",
        "Recommendation",
        "Ajánlás",
        "Recomendación",
        "Recommandation"
    ),
    OlympiadFinalResults(
        "Итоговые результаты",
        "Final results",
        "Végeredmények",
        "Resultados finales",
        "Résultats finaux"
    ),
    OlympiadPreliminaryResults(
        "Предварительные результаты",
        "Preliminary results",
        "Előzetes eredmények",
        "Resultados preliminares",
        "Résultats préliminaires"
    ),
    OlympiadDateTime(
        "Дата и время прохождения",
        "Date and time",
        "Dátum és idő",
        "Fecha y hora",
        "Date et heure"
    ),
    OlympiadDetails(
        "Подробнее",
        "Details",
        "Részletek",
        "Detalles",
        "Détails"
    ),
    OlympiadBack(
        "К олимпиадам",
        "Back to olympiads",
        "Vissza az olimpiákhoz",
        "Volver a las olimpiadas",
        "Retour aux olympiades"
    ),
    OlympiadUnavailable(
        "Олимпиада недоступна",
        "Olympiad is unavailable",
        "Az olimpia nem érhető el",
        "La olimpiada no está disponible",
        "L’olympiade est indisponible"
    ),
    Portfolio(
        "Портфолио",
        "Portfolio",
        "Portfólió",
        "Portafolio",
        "Portfolio"
    ),
    PortfolioUnavailable(
        "Портфолио недоступно",
        "Portfolio is unavailable",
        "A portfólió nem érhető el",
        "El portafolio no está disponible",
        "Le portfolio est indisponible"
    ),
    PortfolioEmpty(
        "В портфолио пока нет данных",
        "No portfolio data yet",
        "Még nincsenek portfólióadatok",
        "Aún no hay datos en el portafolio",
        "Aucune donnée de portfolio pour le moment"
    ),
    PortfolioPartialError(
        "Не удалось загрузить часть данных",
        "Some data could not be loaded",
        "Néhány adatot nem sikerült betölteni",
        "No se pudieron cargar algunos datos",
        "Certaines données n’ont pas pu être chargées"
    ),
    PortfolioAchievements(
        "Достижения",
        "Achievements",
        "Eredmények",
        "Logros",
        "Réalisations"
    ),
    PortfolioPerformance(
        "Успеваемость",
        "Academic performance",
        "Tanulmányi eredmény",
        "Rendimiento académico",
        "Résultats scolaires"
    ),
    PortfolioAverageMark(
        "Средний балл",
        "Average mark",
        "Átlagjegy",
        "Nota media",
        "Moyenne"
    ),
    PortfolioFinalMarks(
        "Итоговые оценки",
        "Final marks",
        "Zárójegyek",
        "Notas finales",
        "Notes finales"
    ),
    PortfolioEvents(
        "Олимпиады и события",
        "Olympiads and events",
        "Olimpiák és események",
        "Olimpiadas y eventos",
        "Olympiades et événements"
    ),
    PortfolioRewards(
        "Награды",
        "Awards",
        "Díjak",
        "Premios",
        "Récompenses"
    ),
    PortfolioDiagnostics(
        "Диагностики",
        "Diagnostics",
        "Diagnosztikák",
        "Diagnósticos",
        "Diagnostics"
    ),
    PortfolioEmployments(
        "Занятия",
        "Classes and activities",
        "Foglalkozások",
        "Clases y actividades",
        "Activités"
    ),
    PortfolioCultural(
        "Культура",
        "Culture",
        "Kultúra",
        "Cultura",
        "Culture"
    ),
    PortfolioShowAll(
        "Показать все",
        "Show all",
        "Összes",
        "Mostrar todo",
        "Tout afficher"
    ),
    PortfolioShowLess(
        "Свернуть",
        "Show less",
        "Kevesebb",
        "Mostrar menos",
        "Afficher moins"
    ),
    PortfolioBestResult(
        "Лучший результат",
        "Best result",
        "Legjobb eredmény",
        "Mejor resultado",
        "Meilleur résultat"
    ),
    PortfolioDiagnosticsCount(
        "Диагностик: %d",
        "Diagnostics: %d",
        "Diagnosztikák: %d",
        "Diagnósticos: %d",
        "Diagnostics : %d"
    ),
    PortfolioOpenResult(
        "Открыть результат",
        "Open result",
        "Eredmény megnyitása",
        "Abrir resultado",
        "Ouvrir le résultat"
    ),
    PortfolioDate(
        "Дата",
        "Date",
        "Dátum",
        "Fecha",
        "Date"
    ),
    PortfolioYear(
        "Учебный год",
        "Academic year",
        "Tanév",
        "Curso académico",
        "Année scolaire"
    ),
    PreviewWithoutSignIn(
        "Предпросмотр без входа",
        "Preview without sign-in",
        "Előnézet bejelentkezés nélkül",
        "Vista previa sin iniciar sesión",
        "Aperçu sans connexion"
    ),
    PreviewMode(
        "Предпросмотр",
        "Preview",
        "Előnézet",
        "Vista previa",
        "Aperçu"
    );

    val text: String
        get() = when (UiLanguage.code) {
            "en" -> en
            "hu" -> hu
            "es" -> es
            "fr" -> fr
            else -> ru
        }

    operator fun invoke(vararg values: Any?): String =
        String.format(UiLanguage.locale, text, *values)
}
