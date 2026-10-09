import React, { useEffect, useState } from 'react';
import { Button, Table } from 'react-bootstrap';
import { Translate, getSortState } from 'react-jhipster';
import { Link, useLocation, useNavigate } from 'react-router';

import { faSort, faSortDown, faSortUp } from '@fortawesome/free-solid-svg-icons';
import { FontAwesomeIcon } from '@fortawesome/react-fontawesome';

import { useAppDispatch, useAppSelector } from 'app/config/store';
import { overrideSortStateWithQueryParams } from 'app/shared/util/entity-utils';
import { ASC, DESC } from 'app/shared/util/pagination.constants';

import { getEntities } from './membership-tier.reducer';

export const MembershipTier = () => {
  const dispatch = useAppDispatch();

  const pageLocation = useLocation();
  const navigate = useNavigate();

  const [sortState, setSortState] = useState(overrideSortStateWithQueryParams(getSortState(pageLocation, 'id'), pageLocation.search));

  const membershipTierList = useAppSelector(state => state.membershipTier.entities);
  const loading = useAppSelector(state => state.membershipTier.loading);

  const getAllEntities = () => {
    dispatch(
      getEntities({
        sort: `${sortState.sort},${sortState.order}`,
      }),
    );
  };

  const sortEntities = () => {
    getAllEntities();
    const endURL = `?sort=${sortState.sort},${sortState.order}`;
    if (pageLocation.search !== endURL) {
      navigate(`${pageLocation.pathname}${endURL}`);
    }
  };

  useEffect(() => {
    sortEntities();
  }, [sortState.order, sortState.sort]);

  const sort = p => () => {
    setSortState({
      ...sortState,
      order: sortState.order === ASC ? DESC : ASC,
      sort: p,
    });
  };

  const handleSyncList = () => {
    sortEntities();
  };

  const getSortIconByFieldName = (fieldName: string) => {
    const sortFieldName = sortState.sort;
    const { order } = sortState;
    if (sortFieldName !== fieldName) {
      return faSort;
    }
    return order === ASC ? faSortUp : faSortDown;
  };

  return (
    <div>
      <h2 id="membership-tier-heading" data-cy="MembershipTierHeading">
        <Translate contentKey="loyaltySystemApp.membershipTier.home.title">Membership Tiers</Translate>
        <div className="d-flex justify-content-end">
          <Button className="me-2" variant="info" onClick={handleSyncList} disabled={loading}>
            <FontAwesomeIcon icon="sync" spin={loading} />{' '}
            <Translate contentKey="loyaltySystemApp.membershipTier.home.refreshListLabel">Refresh List</Translate>
          </Button>
          <Link to="/membership-tier/new" className="btn btn-primary jh-create-entity" id="jh-create-entity" data-cy="entityCreateButton">
            <FontAwesomeIcon icon="plus" />
            &nbsp;
            <Translate contentKey="loyaltySystemApp.membershipTier.home.createLabel">Create new Membership Tier</Translate>
          </Link>
        </div>
      </h2>
      <div className="table-responsive">
        {membershipTierList?.length > 0 ? (
          <Table responsive>
            <thead>
              <tr>
                <th className="hand" onClick={sort('id')}>
                  <Translate contentKey="loyaltySystemApp.membershipTier.id">ID</Translate>{' '}
                  <FontAwesomeIcon icon={getSortIconByFieldName('id')} />
                </th>
                <th className="hand" onClick={sort('name')}>
                  <Translate contentKey="loyaltySystemApp.membershipTier.name">Name</Translate>{' '}
                  <FontAwesomeIcon icon={getSortIconByFieldName('name')} />
                </th>
                <th className="hand" onClick={sort('rankOrder')}>
                  <Translate contentKey="loyaltySystemApp.membershipTier.rankOrder">Rank Order</Translate>{' '}
                  <FontAwesomeIcon icon={getSortIconByFieldName('rankOrder')} />
                </th>
                <th className="hand" onClick={sort('threshold')}>
                  <Translate contentKey="loyaltySystemApp.membershipTier.threshold">Threshold</Translate>{' '}
                  <FontAwesomeIcon icon={getSortIconByFieldName('threshold')} />
                </th>
                <th className="hand" onClick={sort('pointMultiplier')}>
                  <Translate contentKey="loyaltySystemApp.membershipTier.pointMultiplier">Point Multiplier</Translate>{' '}
                  <FontAwesomeIcon icon={getSortIconByFieldName('pointMultiplier')} />
                </th>
                <th className="hand" onClick={sort('evaluationMonths')}>
                  <Translate contentKey="loyaltySystemApp.membershipTier.evaluationMonths">Evaluation Months</Translate>{' '}
                  <FontAwesomeIcon icon={getSortIconByFieldName('evaluationMonths')} />
                </th>
                <th className="hand" onClick={sort('benefits')}>
                  <Translate contentKey="loyaltySystemApp.membershipTier.benefits">Benefits</Translate>{' '}
                  <FontAwesomeIcon icon={getSortIconByFieldName('benefits')} />
                </th>
                <th className="hand" onClick={sort('isActive')}>
                  <Translate contentKey="loyaltySystemApp.membershipTier.isActive">Is Active</Translate>{' '}
                  <FontAwesomeIcon icon={getSortIconByFieldName('isActive')} />
                </th>
                <th className="hand" onClick={sort('version')}>
                  <Translate contentKey="loyaltySystemApp.membershipTier.version">Version</Translate>{' '}
                  <FontAwesomeIcon icon={getSortIconByFieldName('version')} />
                </th>
                <th />
              </tr>
            </thead>
            <tbody>
              {membershipTierList.map(membershipTier => (
                <tr key={`entity-${membershipTier.id}`} data-cy="entityTable">
                  <td>
                    <Button as={Link as any} to={`/membership-tier/${membershipTier.id}`} variant="link" size="sm">
                      {membershipTier.id}
                    </Button>
                  </td>
                  <td>{membershipTier.name}</td>
                  <td>{membershipTier.rankOrder}</td>
                  <td>{membershipTier.threshold}</td>
                  <td>{membershipTier.pointMultiplier}</td>
                  <td>{membershipTier.evaluationMonths}</td>
                  <td>{membershipTier.benefits}</td>
                  <td>{membershipTier.isActive ? 'true' : 'false'}</td>
                  <td>{membershipTier.version}</td>
                  <td className="text-end">
                    <div className="btn-group flex-btn-group-container">
                      <Button
                        as={Link as any}
                        to={`/membership-tier/${membershipTier.id}`}
                        variant="info"
                        size="sm"
                        data-cy="entityDetailsButton"
                      >
                        <FontAwesomeIcon icon="eye" />{' '}
                        <span className="d-none d-md-inline">
                          <Translate contentKey="entity.action.view">View</Translate>
                        </span>
                      </Button>
                      <Button
                        as={Link as any}
                        to={`/membership-tier/${membershipTier.id}/edit`}
                        variant="primary"
                        size="sm"
                        data-cy="entityEditButton"
                      >
                        <FontAwesomeIcon icon="pencil-alt" />{' '}
                        <span className="d-none d-md-inline">
                          <Translate contentKey="entity.action.edit">Edit</Translate>
                        </span>
                      </Button>
                      <Button
                        onClick={() => (globalThis.location.href = `/membership-tier/${membershipTier.id}/delete`)}
                        variant="danger"
                        size="sm"
                        data-cy="entityDeleteButton"
                      >
                        <FontAwesomeIcon icon="trash" />{' '}
                        <span className="d-none d-md-inline">
                          <Translate contentKey="entity.action.delete">Delete</Translate>
                        </span>
                      </Button>
                    </div>
                  </td>
                </tr>
              ))}
            </tbody>
          </Table>
        ) : (
          !loading && (
            <div className="alert alert-warning">
              <Translate contentKey="loyaltySystemApp.membershipTier.home.notFound">No Membership Tiers found</Translate>
            </div>
          )
        )}
      </div>
    </div>
  );
};

export default MembershipTier;
