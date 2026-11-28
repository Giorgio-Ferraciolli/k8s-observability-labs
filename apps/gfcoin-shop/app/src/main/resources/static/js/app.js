// GFCoin Shop - interações simples do frontend
document.addEventListener('DOMContentLoaded', () => {
    // Pré-visualização da foto no formulário de produto
    const input = document.getElementById('photo');
    const preview = document.getElementById('preview');
    const previewImg = document.getElementById('preview-img');
    if (input && preview && previewImg) {
        input.addEventListener('change', () => {
            const file = input.files && input.files[0];
            if (!file) {
                preview.hidden = true;
                return;
            }
            if (file.size > 5 * 1024 * 1024) {
                alert('A foto excede o tamanho máximo de 5 MB.');
                input.value = '';
                preview.hidden = true;
                return;
            }
            previewImg.src = URL.createObjectURL(file);
            preview.hidden = false;
        });
    }

    // Confirmação antes de comprar
    document.querySelectorAll('form[data-confirm]').forEach(form => {
        form.addEventListener('submit', e => {
            if (!confirm(form.dataset.confirm)) {
                e.preventDefault();
            } else {
                const btn = form.querySelector('button[type=submit]');
                if (btn) { btn.disabled = true; btn.textContent = 'Processando...'; }
            }
        });
    });
});
