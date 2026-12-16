import { Component, type ReactNode } from 'react';
import { ErrorState } from '@/components/ui/basics';

/** A page that fails to draw leaves the navigation usable. */
export class PageBoundary extends Component<{ children: ReactNode }, { failed: boolean }> {
  state = { failed: false };

  static getDerivedStateFromError() {
    return { failed: true };
  }

  render() {
    return this.state.failed
      ? <ErrorState error={new Error('This page could not be shown.')} retry={() => this.setState({ failed: false })} />
      : this.props.children;
  }
}
