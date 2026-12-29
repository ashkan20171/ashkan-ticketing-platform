export function validateTicketInput({ title = '', description = '' }) {
  const errors = {};
  const cleanTitle = String(title).trim();
  const cleanDescription = String(description).trim();

  if (cleanTitle.length < 5) errors.title = 'عنوان باید حداقل ۵ نویسه داشته باشد.';
  else if (cleanTitle.length > 100) errors.title = 'عنوان نمی‌تواند بیشتر از ۱۰۰ نویسه باشد.';

  if (cleanDescription.length < 15) errors.description = 'شرح درخواست باید حداقل ۱۵ نویسه داشته باشد.';
  else if (cleanDescription.length > 2000) errors.description = 'شرح درخواست نمی‌تواند بیشتر از ۲۰۰۰ نویسه باشد.';

  return errors;
}
