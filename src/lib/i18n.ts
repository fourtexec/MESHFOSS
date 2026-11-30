import type { UiLanguageCode } from './meshCore';

export interface Translations {
  schedule: string;
  marks: string;
  homeworks: string;
  ranking: string;
  attendance: string;
  moskvenok: string;
  food: string;
  settings: string;
  more: string;
  accounts: string;
  signInMesh: string;
  demoMode: string;
  qrPortalHelp: string;
  openSchoolPortal: string;
  cdzNotStarted: string;
  cdzInProgress: string;
  today: string;
  lessonInProgress: string;
  nextLesson: string;
  lessonsFinished: string;
  minutesLeft: string;
  room: string;
  homework: string;
  subjectAverage: string;
  overallGpa: string;
  targetCalculator: string;
  needMarksToReach: string;
  alreadyReached: string;
  unreachable: string;
  periodMarks: string;
  finalMarks: string;
  all: string;
  pending: string;
  done: string;
  cdzOnly: string;
  classRank: string;
  overallClass: string;
  bySubject: string;
  turnstileLog: string;
  absences: string;
  entered: string;
  exited: string;
  inSchool: string;
  mealBalance: string;
  dailyLimit: string;
  cafeteriaMenu: string;
  preorder: string;
  preordered: string;
  moskvenokCard: string;
  cardNumber: string;
  scanAtTurnstile: string;
  designStyle: string;
  liquidGlass: string;
  frostedGlass: string;
  classicGlass: string;
  plainMaterial: string;
  themePalette: string;
  language: string;
  liquidOptics: string;
  refractionDepth: string;
  chromaticDispersion: string;
  glassBlur: string;
  specularGlow: string;
  dockCustomization: string;
  desktopBuilds: string;
  searchPlaceholder: string;
  emptyHomework: string;
  close: string;
  apply: string;
}

const RU: Translations = {
  qrPortalHelp: 'Для входа откройте МЭШ в браузере и выберите QR-код на странице входа. Дневник в этом окне показывает демонстрационные данные.',
  openSchoolPortal: 'Открыть school.mos.ru',
  cdzNotStarted: 'Не начато',
  cdzInProgress: 'В работе',
  schedule: 'Расписание',
  marks: 'Оценки',
  homeworks: 'Задания',
  ranking: 'Рейтинг',
  attendance: 'Посещаемость',
  moskvenok: 'Москвёнок',
  food: 'Питание',
  settings: 'Настройки',
  more: 'Ещё',
  accounts: 'Аккаунты',
  signInMesh: 'Войти в МЭШ',
  demoMode: 'Демо-профиль МЭШ',
  today: 'Сегодня',
  lessonInProgress: 'Идёт урок',
  nextLesson: 'Следующий урок',
  lessonsFinished: 'Уроки на сегодня завершены',
  minutesLeft: 'мин',
  room: 'каб.',
  homework: 'ДЗ',
  subjectAverage: 'Средний балл',
  overallGpa: 'Общий средний',
  targetCalculator: 'Калькулятор цели',
  needMarksToReach: 'Нужно пятёрок до',
  alreadyReached: 'Цель уже достигнута',
  unreachable: 'Недостижимо только пятёрками',
  periodMarks: 'Текущие оценки',
  finalMarks: 'Итоговые за год',
  all: 'Все',
  pending: 'К выполнению',
  done: 'Выполнено',
  cdzOnly: 'ЦДЗ',
  classRank: 'Место в классе',
  overallClass: 'Общий рейтинг',
  bySubject: 'По предмету',
  turnstileLog: 'Проходы через турникет',
  absences: 'Пропуски по урокам',
  entered: 'Вход',
  exited: 'Выход',
  inSchool: 'В школе',
  mealBalance: 'Баланс питания',
  dailyLimit: 'Дневной лимит',
  cafeteriaMenu: 'Меню буфета и столовой',
  preorder: 'Предзаказ',
  preordered: 'В предзаказе',
  moskvenokCard: 'Карта «Москвёнок»',
  cardNumber: 'Номер карты',
  scanAtTurnstile: 'Покажите QR-код на турникете или в буфете',
  designStyle: 'Стиль интерфейса',
  liquidGlass: 'Liquid Glass (iOS 26)',
  frostedGlass: 'Матовое стекло',
  classicGlass: 'Стекло',
  plainMaterial: 'Material 3',
  themePalette: 'Цветовая тема',
  language: 'Язык интерфейса',
  liquidOptics: 'Оптика Liquid Glass',
  refractionDepth: 'Сила преломления',
  chromaticDispersion: 'Хроматическая дисперсия',
  glassBlur: 'Размытие подложки',
  specularGlow: 'Яркость бликов кромки',
  dockCustomization: 'Состав панели навигации',
  desktopBuilds: 'Сборка Desktop (Windows / Linux / macOS)',
  searchPlaceholder: 'Поиск по предмету или тексту…',
  emptyHomework: 'Нет заданий по выбранному фильтру.',
  close: 'Закрыть',
  apply: 'Применить',
};

const EN: Translations = {
  qrPortalHelp: 'Open MESH in your browser and choose QR code on the sign-in page. This window displays demo diary data.',
  openSchoolPortal: 'Open school.mos.ru',
  cdzNotStarted: 'Not started',
  cdzInProgress: 'In progress',
  schedule: 'Schedule',
  marks: 'Grades',
  homeworks: 'Homework',
  ranking: 'Ranking',
  attendance: 'Attendance',
  moskvenok: 'Moskvenok',
  food: 'Meals',
  settings: 'Settings',
  more: 'More',
  accounts: 'Accounts',
  signInMesh: 'Sign in to MESH',
  demoMode: 'MESH Demo Profile',
  today: 'Today',
  lessonInProgress: 'Lesson in progress',
  nextLesson: 'Up next',
  lessonsFinished: 'All lessons finished for today',
  minutesLeft: 'min',
  room: 'Rm.',
  homework: 'HW',
  subjectAverage: 'Subject GPA',
  overallGpa: 'Overall GPA',
  targetCalculator: 'Target calculator',
  needMarksToReach: '5s needed for',
  alreadyReached: 'Target already reached',
  unreachable: 'Unreachable with 5s alone',
  periodMarks: 'Term grades',
  finalMarks: 'Final year grades',
  all: 'All',
  pending: 'Pending',
  done: 'Done',
  cdzOnly: 'CDZ',
  classRank: 'Class rank',
  overallClass: 'Overall class',
  bySubject: 'By subject',
  turnstileLog: 'School gate entries & exits',
  absences: 'Lesson absences',
  entered: 'Entered',
  exited: 'Exited',
  inSchool: 'In school',
  mealBalance: 'Meal balance',
  dailyLimit: 'Daily limit',
  cafeteriaMenu: 'Cafeteria menu',
  preorder: 'Pre-order',
  preordered: 'Pre-ordered',
  moskvenokCard: 'Moskvenok Pass',
  cardNumber: 'Card number',
  scanAtTurnstile: 'Present QR code at school turnstile or cafeteria',
  designStyle: 'Interface style',
  liquidGlass: 'Liquid Glass (iOS 26)',
  frostedGlass: 'Frosted Glass',
  classicGlass: 'Classic Glass',
  plainMaterial: 'Material 3',
  themePalette: 'Color palette',
  language: 'Language',
  liquidOptics: 'Liquid Glass optics',
  refractionDepth: 'Refraction strength',
  chromaticDispersion: 'Chromatic dispersion',
  glassBlur: 'Backdrop blur',
  specularGlow: 'Specular rim intensity',
  dockCustomization: 'Dock tab customization',
  desktopBuilds: 'Desktop builds (Windows / Linux / macOS)',
  searchPlaceholder: 'Search by subject or keyword…',
  emptyHomework: 'No homework entries match this filter.',
  close: 'Close',
  apply: 'Apply',
};

const ES: Translations = {
  ...EN,
  qrPortalHelp: 'Abra MESH en el navegador y elija el código QR en la página de inicio de sesión. Esta ventana muestra datos de demostración.',
  openSchoolPortal: 'Abrir school.mos.ru',
  cdzNotStarted: 'Sin empezar',
  cdzInProgress: 'En curso',
  schedule: 'Horario',
  marks: 'Notas',
  homeworks: 'Tareas',
  ranking: 'Ranking',
  attendance: 'Asistencia',
  food: 'Comedor',
  settings: 'Ajustes',
  more: 'Más',
  accounts: 'Cuentas',
  signInMesh: 'Entrar en MESH',
  language: 'Idioma',
  themePalette: 'Tema de color',
  designStyle: 'Estilo de interfaz',
};

const FR: Translations = {
  ...EN,
  qrPortalHelp: 'Ouvrez MESH dans le navigateur et choisissez le code QR sur la page de connexion. Cette fenêtre affiche des données de démonstration.',
  openSchoolPortal: 'Ouvrir school.mos.ru',
  cdzNotStarted: 'Non commencé',
  cdzInProgress: 'En cours',
  schedule: 'Emploi du temps',
  marks: 'Notes',
  homeworks: 'Devoirs',
  ranking: 'Classement',
  attendance: 'Présence',
  food: 'Cantine',
  settings: 'Paramètres',
  more: 'Plus',
  accounts: 'Comptes',
  signInMesh: 'Connexion MESH',
  language: 'Langue',
  themePalette: 'Palette',
  designStyle: 'Style visuel',
};

const HU: Translations = {
  ...EN,
  qrPortalHelp: 'Nyissa meg a MESH portált a böngészőben, és válassza a QR-kódot a bejelentkezési oldalon. Ez az ablak bemutató naplót jelenít meg.',
  openSchoolPortal: 'A school.mos.ru megnyitása',
  cdzNotStarted: 'Még nem kezdődött el',
  cdzInProgress: 'Folyamatban',
  schedule: 'Órarend',
  marks: 'Jegyek',
  homeworks: 'Házi feladat',
  ranking: 'Rangsor',
  attendance: 'Jelenlét',
  food: 'Étkezés',
  settings: 'Beállítások',
  more: 'Több',
  accounts: 'Fiókok',
  signInMesh: 'Bejelentkezés',
  language: 'Nyelv',
  themePalette: 'Színtéma',
  designStyle: 'Felület stílusa',
};

const DICTS: Record<UiLanguageCode, Translations> = {
  ru: RU,
  en: EN,
  es: ES,
  fr: FR,
  hu: HU,
};

export function t(lang: UiLanguageCode): Translations {
  return DICTS[lang] ?? RU;
}
