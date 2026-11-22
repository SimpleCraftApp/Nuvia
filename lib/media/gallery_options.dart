enum GallerySort {
  takenNewest('Date taken · Newest first', true),
  takenOldest('Date taken · Oldest first', true),
  addedNewest('Date added · Newest first', true),
  addedOldest('Date added · Oldest first', true),
  nameAscending('Filename · A to Z', false),
  nameDescending('Filename · Z to A', false),
  sizeLargest('File size · Largest first', false),
  sizeSmallest('File size · Smallest first', false);

  const GallerySort(this.label, this.isDate);
  final String label;
  final bool isDate;
  bool get usesCaptureDate => this == takenNewest || this == takenOldest;
}

enum GalleryGrouping {
  none('None'),
  day('Day'),
  month('Month'),
  year('Year');

  const GalleryGrouping(this.label);
  final String label;
}
