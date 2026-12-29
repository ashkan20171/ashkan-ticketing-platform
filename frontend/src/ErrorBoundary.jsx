import React from 'react';

export default class ErrorBoundary extends React.Component {
  constructor(props) {
    super(props);
    this.state = { hasError: false };
  }

  static getDerivedStateFromError() {
    return { hasError: true };
  }

  componentDidCatch(error, info) {
    // Replace with an observability service when the production backend is introduced.
    console.error('Ashkan Ticketing UI error:', error, info);
  }

  render() {
    if (this.state.hasError) {
      return (
        <main className="fatal-error" dir="rtl" role="alert">
          <div className="fatal-error-card">
            <h1>مشکلی در نمایش صفحه رخ داد</h1>
            <p>می‌توانید صفحه را دوباره بارگذاری کنید. اطلاعات ذخیره‌شده محلی پاک نمی‌شوند.</p>
            <button onClick={() => window.location.reload()}>بارگذاری مجدد</button>
          </div>
        </main>
      );
    }
    return this.props.children;
  }
}
