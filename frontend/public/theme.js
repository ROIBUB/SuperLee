// Applies the saved theme before the first paint
(function () {
  var saved = localStorage.getItem('superlee-theme');
  var dark = saved === 'dark' || (saved !== 'light' && matchMedia('(prefers-color-scheme: dark)').matches);
  document.documentElement.classList.toggle('dark', dark);
})();
