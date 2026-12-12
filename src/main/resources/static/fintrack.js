document.querySelectorAll('.toggle-password').forEach(button => {
    button.addEventListener('click', () => {
        const input = button.parentElement.querySelector('input');
        const visible = input.type === 'password';
        input.type = visible ? 'text' : 'password';
        button.textContent = visible ? 'Hide' : 'Show';
        button.setAttribute('aria-label', (visible ? 'Hide ' : 'Show ') + input.name + ' password');
    });
});
const menu = document.querySelector('.mobile-menu');
const sidebar = document.getElementById('sidebar');
menu?.addEventListener('click', () => {
    const open = sidebar.classList.toggle('open');
    menu.setAttribute('aria-expanded', String(open));
});
document.addEventListener('keydown', event => {
    if (event.key === 'Escape' && sidebar?.classList.contains('open')) {
        sidebar.classList.remove('open');
        menu.setAttribute('aria-expanded', 'false');
        menu.focus();
    }
});
document.querySelectorAll('#sidebar nav a').forEach(link => {
    if (location.pathname.startsWith(link.getAttribute('href'))) link.setAttribute('aria-current', 'page');
});
const dialog = document.getElementById('confirm-dialog');
let pendingForm;
document.querySelectorAll('form[data-confirm]').forEach(form => form.addEventListener('submit', event => {
    event.preventDefault();
    pendingForm = form;
    dialog.showModal();
    dialog.querySelector('[value="cancel"]').focus();
}));
dialog?.querySelector('[data-cancel]').addEventListener('click', () => dialog.close());
dialog?.querySelector('[data-delete-confirm]').addEventListener('click', () => {
    const confirmedForm = pendingForm;
    dialog.close();
    if (confirmedForm) confirmedForm.submit();
});
dialog?.addEventListener('close', () => { pendingForm = undefined; });
dialog?.addEventListener('cancel', () => { pendingForm = undefined; });
document.querySelectorAll('select[data-type]').forEach(type => {
    const categories = type.form.querySelector('[data-categories]');
    function update() {
        [...categories.options].forEach(option => { option.disabled = option.dataset.type !== type.value; option.hidden = option.disabled; });
        if (categories.selectedOptions[0]?.disabled) categories.value = [...categories.options].find(option => !option.disabled)?.value || '';
    }
    type.addEventListener('change', update);
    update();
});
