'use client';

export default function FAQ() {
  const faqs = [
    {
      question: "How do I track my order?",
      answer: "Once your order ships, you'll receive an email with a tracking number. You can also view your order status in your account dashboard."
    },
    {
      question: "What is your return policy?",
      answer: "We offer a 30-day return policy for most items. Products must be unused and in original packaging. Refunds are processed within 5-7 business days."
    },
    {
      question: "Do you ship internationally?",
      answer: "Currently, we only ship within the United States. International shipping may be available in the future."
    },
    {
      question: "How can I cancel my order?",
      answer: "Orders can be cancelled within 24 hours of placement. After that, the order enters processing and cannot be cancelled. Please contact customer support for assistance."
    },
    {
      question: "What payment methods do you accept?",
      answer: "We accept all major credit cards (Visa, MasterCard, American Express, Discover) through our secure Stripe payment processor."
    },
    {
      question: "How do I reset my password?",
      answer: "Click on 'Forgot Password' on the login page and enter your email. You'll receive a reset link within a few minutes."
    },
    {
      question: "Can I change my shipping address after ordering?",
      answer: "If your order hasn't shipped yet, contact customer support immediately. Once shipped, the address cannot be changed."
    },
    {
      question: "Do you offer gift cards?",
      answer: "Gift cards are coming soon! Sign up for our newsletter to be notified when they become available."
    }
  ];

  return (
    <div className="faq-container">
      <h1>Frequently Asked Questions</h1>
      <p className="subtitle">Find answers to common questions about our products and services</p>

      <div className="faq-list">
        {faqs.map((faq, index) => (
          <details key={index} className="faq-item">
            <summary>{faq.question}</summary>
            <p>{faq.answer}</p>
          </details>
        ))}
      </div>

      <div className="contact-section">
        <h2>Still have questions?</h2>
        <p>Contact our support team at <a href="mailto:support@i-love-shopping.com">support@i-love-shopping.com</a></p>
        <a href="/contact" className="btn-contact">Contact Us</a>
      </div>

      <style jsx>{`
        .faq-container {
          max-width: 800px;
          margin: 0 auto;
          padding: 3rem 1.5rem;
        }

        h1 {
          font-size: 2.5rem;
          text-align: center;
          margin-bottom: 0.5rem;
          color: #333;
        }

        .subtitle {
          text-align: center;
          color: #666;
          font-size: 1.125rem;
          margin-bottom: 3rem;
        }

        .faq-list {
          display: flex;
          flex-direction: column;
          gap: 1rem;
        }

        .faq-item {
          background: white;
          border: 1px solid #e0e0e0;
          border-radius: 8px;
          padding: 1.5rem;
          cursor: pointer;
          transition: all 0.3s ease;
        }

        .faq-item:hover {
          border-color: #667eea;
          box-shadow: 0 4px 12px rgba(102, 126, 234, 0.1);
        }

        .faq-item[open] {
          border-color: #667eea;
        }

        summary {
          font-weight: 600;
          font-size: 1.125rem;
          color: #333;
          list-style: none;
          display: flex;
          justify-content: space-between;
          align-items: center;
        }

        summary::-webkit-details-marker {
          display: none;
        }

        summary::after {
          content: '+';
          font-size: 1.5rem;
          color: #667eea;
          font-weight: bold;
        }

        .faq-item[open] summary::after {
          content: '−';
        }

        .faq-item p {
          margin-top: 1rem;
          color: #666;
          line-height: 1.6;
        }

        .contact-section {
          margin-top: 4rem;
          padding: 2rem;
          background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
          border-radius: 12px;
          text-align: center;
          color: white;
        }

        .contact-section h2 {
          margin: 0 0 1rem;
          color: white;
        }

        .contact-section p {
          margin-bottom: 1.5rem;
        }

        .contact-section a {
          color: white;
          text-decoration: underline;
        }

        .btn-contact {
          display: inline-block;
          padding: 0.875rem 2rem;
          background: white;
          color: #667eea;
          text-decoration: none;
          border-radius: 8px;
          font-weight: 600;
          transition: all 0.3s ease;
        }

        .btn-contact:hover {
          transform: translateY(-2px);
          box-shadow: 0 8px 20px rgba(0, 0, 0, 0.2);
        }

        @media (max-width: 768px) {
          h1 {
            font-size: 2rem;
          }

          .faq-item {
            padding: 1rem;
          }

          summary {
            font-size: 1rem;
          }
        }
      `}</style>
    </div>
  );
}
